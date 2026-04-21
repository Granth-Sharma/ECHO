package services;

import models.Location;
import models.Route;
import org.json.JSONArray;
import org.json.JSONObject;
import utils.HttpClientUtil;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class RoutingService {

    private final String apiKey;

    public RoutingService() {
        this.apiKey = loadApiKey();
    }

    private String loadApiKey() {
        try (InputStream in = getClass().getResourceAsStream("/config.properties")) {
            if (in == null) {
                throw new IllegalStateException("config.properties not found on classpath");
            }
            Properties props = new Properties();
            props.load(in);
            String key = props.getProperty("openrouteservice.api.key");
            if (key == null || key.isBlank()) {
                throw new IllegalStateException("OpenRouteService API key missing in config.properties");
            }
            return key;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load config.properties", e);
        }
    }

    public Route getRoute(Location origin, Location destination, java.util.List<models.Incident> incidents) {
        try {
            String url = "https://api.openrouteservice.org/v2/directions/driving-car";
            JSONObject body = new JSONObject();
            JSONArray coords = new JSONArray();
            JSONArray start = new JSONArray();
            start.put(origin.getLng());
            start.put(origin.getLat());
            JSONArray end = new JSONArray();
            end.put(destination.getLng());
            end.put(destination.getLat());
            coords.put(start);

            // Basic: just origin->destination
            coords.put(end);
            body.put("coordinates", coords);

            JSONObject options = new JSONObject();
            if (incidents != null && !incidents.isEmpty()) {
                JSONObject avoidPolygons = new JSONObject();
                avoidPolygons.put("type", "MultiPolygon");
                JSONArray multiPolygonCoords = new JSONArray();
                for (int m = 0; m < incidents.size(); m++) {
                    models.Incident inc = incidents.get(m);
                    JSONArray ring = new JSONArray();
                    int numPoints = 12; // Hexa-decagon approximation
                    double radiusKm = inc.getRadiusMeters() / 1000.0;
                    double centerLat = inc.getLat();
                    double centerLng = inc.getLng();
                    for (int i = 0; i < numPoints; i++) {
                        double angle = Math.toRadians((360.0 / numPoints) * i);
                        double dLat = radiusKm / 111.32; // 1 degree lat is ~111.32km
                        double dLng = radiusKm / (111.32 * Math.cos(Math.toRadians(centerLat)));
                        JSONArray point = new JSONArray();
                        point.put(centerLng + dLng * Math.cos(angle));
                        point.put(centerLat + dLat * Math.sin(angle));
                        ring.put(point);
                    }
                    // A single polygon consists of an array of rings.
                    JSONArray singlePolygon = new JSONArray();
                    singlePolygon.put(ring);
                    multiPolygonCoords.put(singlePolygon);
                }
                avoidPolygons.put("coordinates", multiPolygonCoords);
                options.put("avoid_polygons", avoidPolygons);
            }
            body.put("options", options);

            String response = HttpClientUtil.postJson(url, body.toString(),
                    "Authorization", apiKey);
            if (response == null || response.isBlank()) {
                System.out.println("RoutingService API Error: empty response (Quota limit reached or network error)");
                return generateFallbackRoute(origin, destination);
            }

            JSONObject root = new JSONObject(response);
            if (!root.has("routes")) {
                System.out.println("RoutingService API Error: " + response);
                return generateFallbackRoute(origin, destination);
            }
            JSONArray routes = root.getJSONArray("routes");
            if (routes.isEmpty()) {
                System.out.println("RoutingService API Error: No routes found.");
                return generateFallbackRoute(origin, destination);
            }
            JSONObject routeData = routes.getJSONObject(0);
            JSONObject summary = routeData.getJSONObject("summary");
            double distanceMeters = summary.getDouble("distance");
            double durationSeconds = summary.getDouble("duration");

            Route route = new Route();
            route.setOrigin(origin);
            route.setDestination(destination);
            route.setDistanceKm(distanceMeters / 1000.0);
            route.setDurationMin(durationSeconds / 60.0);

            String geometryStr = routeData.getString("geometry");
            List<double[]> polyline = decodePolyline(geometryStr);
            route.setPolylineCoords(polyline);

            List<String> directions = new ArrayList<>();
            JSONArray segments = routeData.getJSONArray("segments");
            for (int i = 0; i < segments.length(); i++) {
                JSONArray steps = segments.getJSONObject(i).getJSONArray("steps");
                for (int j = 0; j < steps.length(); j++) {
                    JSONObject step = steps.getJSONObject(j);
                    String instr = step.getString("instruction");
                    double stepDist = step.getDouble("distance");
                    directions.add(String.format("%s (%.0f m)", instr, stepDist));
                }
            }
            route.setDirections(directions);

            return route;
        } catch (Exception e) {
            System.out.println("RoutingService Exception: " + e.getMessage());
            return generateFallbackRoute(origin, destination);
        }
    }

    private Route generateFallbackRoute(Location origin, Location destination) {
        System.out.println("Generating fallback straight-line route due to API failure.");
        Route fallback = new Route();
        fallback.setOrigin(origin);
        fallback.setDestination(destination);
        
        // Approximate distance using Haversine formula
        double R = 6371; // Earth radius in km
        double dLat = Math.toRadians(destination.getLat() - origin.getLat());
        double dLon = Math.toRadians(destination.getLng() - origin.getLng());
        double a = Math.sin(dLat/2) * Math.sin(dLat/2) +
                   Math.cos(Math.toRadians(origin.getLat())) * Math.cos(Math.toRadians(destination.getLat())) *
                   Math.sin(dLon/2) * Math.sin(dLon/2);
        double distKm = R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1-a));
        
        fallback.setDistanceKm(distKm);
        fallback.setDurationMin((distKm / 40.0) * 60.0); // Assume 40km/h
        
        List<double[]> polyline = new ArrayList<>();
        polyline.add(new double[]{origin.getLat(), origin.getLng()});
        polyline.add(new double[]{destination.getLat(), destination.getLng()});
        fallback.setPolylineCoords(polyline);
        
        List<String> directions = new ArrayList<>();
        directions.add(String.format("Direct straight-line fallback generated (%.1f km).", distKm));
        directions.add("Head straight towards your destination using local roads.");
        directions.add("API Route parsing failed or Daily API quota limit was reached.");
        fallback.setDirections(directions);
        
        return fallback;
    }

    private List<double[]> decodePolyline(String encoded) {
        List<double[]> polyline = new ArrayList<>();
        int index = 0, len = encoded.length();
        int lat = 0, lng = 0;

        while (index < len) {
            int b, shift = 0, result = 0;
            do {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            int dlat = ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            lat += dlat;

            shift = 0;
            result = 0;
            do {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            int dlng = ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            lng += dlng;

            polyline.add(new double[] {
                    ((double) lat / 1E5), ((double) lng / 1E5)
            });
        }
        return polyline;
    }
}

