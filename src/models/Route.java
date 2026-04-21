package models;

import java.util.ArrayList;
import java.util.List;

public class Route {
    private Location origin;
    private Location destination;
    private double distanceKm;
    private double durationMin;
    private List<double[]> polylineCoords = new ArrayList<>();
    private boolean safe = true;
    private String warningMessage;
    private List<String> directions = new ArrayList<>();

    public Location getOrigin() {
        return origin;
    }

    public void setOrigin(Location origin) {
        this.origin = origin;
    }

    public Location getDestination() {
        return destination;
    }

    public void setDestination(Location destination) {
        this.destination = destination;
    }

    public double getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(double distanceKm) {
        this.distanceKm = distanceKm;
    }

    public double getDurationMin() {
        return durationMin;
    }

    public void setDurationMin(double durationMin) {
        this.durationMin = durationMin;
    }

    public List<double[]> getPolylineCoords() {
        return polylineCoords;
    }

    public void setPolylineCoords(List<double[]> polylineCoords) {
        this.polylineCoords = polylineCoords;
    }

    public boolean isSafe() {
        return safe;
    }

    public void setSafe(boolean safe) {
        this.safe = safe;
    }

    public String getWarningMessage() {
        return warningMessage;
    }

    public void setWarningMessage(String warningMessage) {
        this.warningMessage = warningMessage;
    }

    public List<String> getDirections() {
        return directions;
    }

    public void setDirections(List<String> directions) {
        this.directions = directions;
    }

    public String getPolylineCoordsJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("[");
        for (int i = 0; i < polylineCoords.size(); i++) {
            double[] c = polylineCoords.get(i);
            sb.append("[").append(c[0]).append(",").append(c[1]).append("]"); // Leaflet: [lat,lng]
            if (i < polylineCoords.size() - 1) {
                sb.append(",");
            }
        }
        sb.append("]");
        return sb.toString();
    }
}

