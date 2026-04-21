package services;

import models.Location;
import org.json.JSONArray;
import org.json.JSONObject;
import utils.HttpClientUtil;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class GeocodingService {

    private static final String NOMINATIM_URL = "https://nominatim.openstreetmap.org/search";

    public Location geocode(String address) {
        try {
            String encoded = URLEncoder.encode(address, StandardCharsets.UTF_8);
            String url = NOMINATIM_URL + "?format=json&limit=1&q=" + encoded;
            Map<String, String> headers = new HashMap<>();
            headers.put("User-Agent", "ECHO-Disaster-App/1.0");
            String response = HttpClientUtil.get(url, headers);
            if (response == null || response.isBlank()) {
                System.out.println("Geocoding API Error: Empty Response");
                return null;
            }
            JSONArray arr = new JSONArray(response);
            if (arr.isEmpty()) {
                System.out.println("Geocoding API Error: No results for address: " + address);
                return null;
            }
            JSONObject obj = arr.getJSONObject(0);
            double lat = Double.parseDouble(obj.getString("lat"));
            double lon = Double.parseDouble(obj.getString("lon"));
            System.out.println("Geocoded " + address + " to " + lat + ", " + lon);
            return new Location(lat, lon, address);
        } catch (Exception e) {
            System.out.println("Geocoding Exception for " + address + ": " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
}

