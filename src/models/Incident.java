package models;

public class Incident {
    private String id;
    private String title;
    private String type;
    private String scale;
    private String threatLevel;
    private String description;
    private String address;
    private double lat;
    private double lng;
    private String reporterName;
    private String contact;
    private String additionalContactInfo;
    private String timestamp;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getScale() {
        return scale;
    }

    public void setScale(String scale) {
        this.scale = scale;
    }

    public String getThreatLevel() {
        return threatLevel;
    }

    public void setThreatLevel(String threatLevel) {
        this.threatLevel = threatLevel;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public double getLat() {
        return lat;
    }

    public void setLat(double lat) {
        this.lat = lat;
    }

    public double getLng() {
        return lng;
    }

    public void setLng(double lng) {
        this.lng = lng;
    }

    public String getReporterName() {
        return reporterName;
    }

    public void setReporterName(String reporterName) {
        this.reporterName = reporterName;
    }

    public String getContact() {
        return contact;
    }

    public void setContact(String contact) {
        this.contact = contact;
    }

    public String getAdditionalContactInfo() {
        return additionalContactInfo;
    }

    public void setAdditionalContactInfo(String additionalContactInfo) {
        this.additionalContactInfo = additionalContactInfo;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public int getThreatRank() {
        return switch (threatLevel == null ? "" : threatLevel) {
            case "Low" -> 1;
            case "Moderate" -> 2;
            case "High" -> 3;
            case "Critical" -> 4;
            default -> 0;
        };
    }

    public double getRadiusMeters() {
        if (scale == null) return 1500;
        if (scale.startsWith("Local")) return 1500;
        if (scale.startsWith("Moderate")) return 3500;
        if (scale.startsWith("Large")) return 7500;
        if (scale.startsWith("Catastrophic")) return 15000;
        return 1500;
    }
}

