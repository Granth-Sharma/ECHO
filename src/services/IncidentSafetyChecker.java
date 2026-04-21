package services;

import models.Incident;
import models.Route;

import java.util.List;

public class IncidentSafetyChecker {

    public void evaluateRouteSafety(Route route, List<Incident> incidents) {
        boolean highDanger = false;
        boolean moderateDanger = false;

        if (route.getPolylineCoords() == null || route.getPolylineCoords().isEmpty()) {
            route.setSafe(true);
            return;
        }

        for (Incident incident : incidents) {
            int rank = incident.getThreatRank();
            double radius = incident.getRadiusMeters();
            for (double[] coord : route.getPolylineCoords()) {
                double lng = coord[0];
                double lat = coord[1];
                double dist = haversine(incident.getLat(), incident.getLng(), lat, lng);
                double distMeters = dist * 1000.0;
                if (distMeters <= radius) {
                    if (rank >= 3) {
                        highDanger = true;
                    } else if (rank == 2) {
                        moderateDanger = true;
                    }
                }
            }
        }

        if (highDanger) {
            route.setSafe(false);
            route.setWarningMessage("Route passes near high/critical danger zones. Consider alternate paths.");
        } else if (moderateDanger) {
            route.setSafe(false);
            route.setWarningMessage("Route passes near moderate threat areas. Proceed with caution.");
        } else {
            route.setSafe(true);
            route.setWarningMessage(null);
        }
    }

    private double haversine(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371; // km
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }
}

