package services;

import models.Incident;
import org.json.JSONArray;
import org.json.JSONObject;
import utils.SessionManager;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class IncidentStorageService {

    private final Path incidentPath;

    public IncidentStorageService() {
        this.incidentPath = Paths.get("data", "incidents.json");
        ensureFileExists();
    }

    private void ensureFileExists() {
        try {
            if (!Files.exists(incidentPath.getParent())) {
                Files.createDirectories(incidentPath.getParent());
            }
            if (!Files.exists(incidentPath)) {
                Files.writeString(incidentPath, "[]", StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            // ignore
        }
    }

    public synchronized void saveIncident(Incident incident) {
        // Save to Database
        try (Connection conn = DatabaseService.getConnection()) {
            String sql = "INSERT INTO incidents (user_id, title, type, scale, threat_level, description, address, lat, lng, reporter, contact, additional_contact_info) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, SessionManager.getCurrentUser().getId());
                stmt.setString(2, incident.getTitle());
                stmt.setString(3, incident.getType());
                stmt.setString(4, incident.getScale());
                stmt.setString(5, incident.getThreatLevel());
                stmt.setString(6, incident.getDescription());
                stmt.setString(7, incident.getAddress());
                stmt.setDouble(8, incident.getLat());
                stmt.setDouble(9, incident.getLng());
                stmt.setString(10, incident.getReporterName());
                stmt.setString(11, incident.getContact());
                stmt.setString(12, incident.getAdditionalContactInfo());
                stmt.executeUpdate();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Fallback: append to json for complete backward compatibility
        List<Incident> all = loadIncidentsFromJson();
        all.add(incident);
        saveJson(all);
    }

    public synchronized void deleteIncident(String id) {
        // Delete from Database
        if (SessionManager.getCurrentUser() != null) {
            try (Connection conn = DatabaseService.getConnection()) {
                String sql = "DELETE FROM incidents WHERE id = ? AND user_id = ?";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setInt(1, Integer.parseInt(id));
                    stmt.setInt(2, SessionManager.getCurrentUser().getId());
                    stmt.executeUpdate();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        // Fallback/Sync: remove from json
        List<Incident> all = loadIncidentsFromJson();
        all.removeIf(inc -> inc.getId() != null && inc.getId().equals(id));
        saveJson(all);
    }

    public synchronized List<Incident> loadUserIncidents() {
        List<Incident> list = new ArrayList<>();
        if (SessionManager.getCurrentUser() != null) {
            try (Connection conn = DatabaseService.getConnection()) {
                String sql = "SELECT * FROM incidents WHERE user_id = ? ORDER BY reported_at DESC";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setInt(1, SessionManager.getCurrentUser().getId());
                    try (ResultSet rs = stmt.executeQuery()) {
                        while (rs.next()) {
                            Incident inc = new Incident();
                            inc.setId(String.valueOf(rs.getInt("id")));
                            inc.setTitle(rs.getString("title"));
                            inc.setType(rs.getString("type"));
                            inc.setScale(rs.getString("scale"));
                            inc.setThreatLevel(rs.getString("threat_level"));
                            inc.setDescription(rs.getString("description"));
                            inc.setAddress(rs.getString("address"));
                            inc.setLat(rs.getDouble("lat"));
                            inc.setLng(rs.getDouble("lng"));
                            inc.setReporterName(rs.getString("reporter"));
                            inc.setContact(rs.getString("contact"));
                            inc.setAdditionalContactInfo(rs.getString("additional_contact_info"));

                            java.sql.Timestamp ts = rs.getTimestamp("reported_at");
                            if (ts != null) {
                                inc.setTimestamp(ts.toString());
                            }

                            list.add(inc);
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return list;
    }

    private void saveJson(List<Incident> all) {
        JSONArray arr = new JSONArray();
        for (Incident inc : all) {
            JSONObject obj = new JSONObject();
            obj.put("id", inc.getId());
            obj.put("title", inc.getTitle());
            obj.put("type", inc.getType());
            obj.put("scale", inc.getScale());
            obj.put("threatLevel", inc.getThreatLevel());
            obj.put("description", inc.getDescription());
            obj.put("address", inc.getAddress());
            obj.put("lat", inc.getLat());
            obj.put("lng", inc.getLng());
            obj.put("reporterName", inc.getReporterName());
            obj.put("contact", inc.getContact());
            obj.put("additionalContactInfo", inc.getAdditionalContactInfo());
            obj.put("timestamp", inc.getTimestamp());
            arr.put(obj);
        }
        try {
            Files.writeString(incidentPath, arr.toString(2), StandardCharsets.UTF_8);
        } catch (IOException e) {
            // ignore
        }
    }

    public synchronized List<Incident> loadIncidents() {
        List<Incident> list = new ArrayList<>();
        if (SessionManager.getCurrentUser() != null) {
            try (Connection conn = DatabaseService.getConnection()) {
                String sql = "SELECT * FROM incidents ORDER BY reported_at DESC";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    try (ResultSet rs = stmt.executeQuery()) {
                        while (rs.next()) {
                            Incident inc = new Incident();
                            inc.setId(String.valueOf(rs.getInt("id")));
                            inc.setTitle(rs.getString("title"));
                            inc.setType(rs.getString("type"));
                            inc.setScale(rs.getString("scale"));
                            inc.setThreatLevel(rs.getString("threat_level"));
                            inc.setDescription(rs.getString("description"));
                            inc.setAddress(rs.getString("address"));
                            inc.setLat(rs.getDouble("lat"));
                            inc.setLng(rs.getDouble("lng"));
                            inc.setReporterName(rs.getString("reporter"));
                            inc.setContact(rs.getString("contact"));
                            inc.setAdditionalContactInfo(rs.getString("additional_contact_info"));
                            
                            java.sql.Timestamp ts = rs.getTimestamp("reported_at");
                            if (ts != null) {
                                inc.setTimestamp(ts.toString());
                            }
                            
                            list.add(inc);
                        }
                        return list; // Return DB list if successful
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                // Return fallback if db fails
            }
        }
        
        return loadIncidentsFromJson();
    }

    private List<Incident> loadIncidentsFromJson() {
        List<Incident> list = new ArrayList<>();
        try {
            if (!Files.exists(incidentPath)) {
                return list;
            }
            String content = Files.readString(incidentPath, StandardCharsets.UTF_8);
            if (content == null || content.isBlank()) return list;
            JSONArray arr = new JSONArray(content);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                Incident inc = new Incident();
                inc.setId(obj.optString("id"));
                inc.setTitle(obj.optString("title"));
                inc.setType(obj.optString("type"));
                inc.setScale(obj.optString("scale"));
                inc.setThreatLevel(obj.optString("threatLevel"));
                inc.setDescription(obj.optString("description"));
                inc.setAddress(obj.optString("address"));
                inc.setLat(obj.optDouble("lat"));
                inc.setLng(obj.optDouble("lng"));
                inc.setReporterName(obj.optString("reporterName"));
                inc.setContact(obj.optString("contact"));
                inc.setAdditionalContactInfo(obj.optString("additionalContactInfo"));
                inc.setTimestamp(obj.optString("timestamp"));
                list.add(inc);
            }
        } catch (Exception e) {
            return list;
        }
        return list;
    }
}

