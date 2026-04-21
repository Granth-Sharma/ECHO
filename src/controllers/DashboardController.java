package controllers;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import models.Incident;
import services.DatabaseService;
import utils.SceneManager;
import utils.SessionManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class DashboardController {

    @FXML private VBox root;
    @FXML private ScrollPane mainScrollPane;
    @FXML private Button themeToggleBtn;
    @FXML private MenuButton userMenuBtn;
    @FXML private Label liveActiveIncidents;
    @FXML private Label liveRoutesCalculated;
    @FXML private Label statActiveIncidents;
    @FXML private Label statRoutesCalculated;
    @FXML private HBox recentIncidentsBox;
    @FXML private WebView dashboardMap;

    @FXML
    public void initialize() {
        if (!SessionManager.isLoggedIn()) {
            Platform.runLater(() -> SceneManager.navigateTo("login.fxml"));
            return;
        }

        userMenuBtn.setText(SessionManager.getCurrentUser().getFullName());
        
        SceneManager.enhanceScrollSpeed(mainScrollPane);
        updateThemeButton();
        
        loadDashboardData();
    }

    @FXML
    void navThemeToggle() {
        SceneManager.toggleDarkMode(root);
        updateThemeButton();
    }

    private void updateThemeButton() {
        themeToggleBtn.setText(SceneManager.isDarkMode() ? "☀️" : "🌙");
    }

    private void loadDashboardData() {
        Task<DashboardData> loadTask = new Task<>() {
            @Override
            protected DashboardData call() throws Exception {
                DashboardData data = new DashboardData();
                int userId = SessionManager.getCurrentUser().getId();

                try (Connection conn = DatabaseService.getConnection()) {
                    // Count incidents
                    String incSql = "SELECT COUNT(*) FROM incidents";
                    try (PreparedStatement stmt = conn.prepareStatement(incSql)) {
                        ResultSet rs = stmt.executeQuery();
                        if (rs.next()) data.incidentCount = rs.getInt(1);
                    }

                    // Count routes
                    String rSql = "SELECT COUNT(*) FROM routes WHERE user_id = ?";
                    try (PreparedStatement stmt = conn.prepareStatement(rSql)) {
                        stmt.setInt(1, userId);
                        ResultSet rs = stmt.executeQuery();
                        if (rs.next()) data.routeCount = rs.getInt(1);
                    }

                    // Get recent incidents
                    String recSql = "SELECT * FROM incidents ORDER BY reported_at DESC LIMIT 3";
                    try (PreparedStatement stmt = conn.prepareStatement(recSql)) {
                        ResultSet rs = stmt.executeQuery();
                        while (rs.next()) {
                            Incident inc = new Incident();
                            inc.setId(String.valueOf(rs.getInt("id")));
                            inc.setTitle(rs.getString("title"));
                            inc.setType(rs.getString("type"));
                            inc.setScale(rs.getString("scale"));
                            inc.setThreatLevel(rs.getString("threat_level"));
                            inc.setAddress(rs.getString("address"));
                            list.add(inc);
                        }
                    }
                    // Get ALL incidents for the map
                    String allSql = "SELECT * FROM incidents";
                    try (PreparedStatement stmt = conn.prepareStatement(allSql)) {
                        ResultSet rs = stmt.executeQuery();
                        while (rs.next()) {
                            Incident inc = new Incident();
                            inc.setId(String.valueOf(rs.getInt("id")));
                            inc.setTitle(rs.getString("title"));
                            inc.setThreatLevel(rs.getString("threat_level"));
                            inc.setLat(rs.getDouble("lat"));
                            inc.setLng(rs.getDouble("lng"));
                            inc.setScale(rs.getString("scale"));
                            allList.add(inc);
                        }
                    }
                }
                data.recent = list;
                data.allIncidents = allList;
                return data;
            }
            List<Incident> list = new ArrayList<>();
            List<Incident> allList = new ArrayList<>();
        };

        loadTask.setOnSucceeded(e -> {
            DashboardData data = loadTask.getValue();
            
            String incStr = String.valueOf(data.incidentCount);
            liveActiveIncidents.setText(incStr);
            statActiveIncidents.setText(incStr);

            String routesStr = String.valueOf(data.routeCount);
            liveRoutesCalculated.setText(routesStr);
            statRoutesCalculated.setText(routesStr);

            populateRecentIncidents(data.recent);
            setupMap(data.allIncidents);
        });

        loadTask.setOnFailed(e -> {
            // Handle error silently with placeholders
            populateRecentIncidents(new ArrayList<>());
        });

        new Thread(loadTask).start();
    }

    private void populateRecentIncidents(List<Incident> incidents) {
        recentIncidentsBox.getChildren().clear();

        for (int i = 0; i < 3; i++) {
            if (i < incidents.size()) {
                recentIncidentsBox.getChildren().add(createIncidentCard(incidents.get(i)));
            } else {
                recentIncidentsBox.getChildren().add(createPlaceholderCard());
            }
        }
    }

    private VBox createIncidentCard(Incident inc) {
        VBox card = new VBox();
        card.getStyleClass().add("card");
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setStyle("-fx-overflow: hidden;");

        String colorHex;
        String threat = inc.getThreatLevel() != null ? inc.getThreatLevel() : "Low";
        switch (threat) {
            case "Critical": colorHex = "#9f403d"; break;
            case "High": colorHex = "#e05a00"; break;
            case "Moderate": colorHex = "#fdc003"; break;
            default: colorHex = "#006876"; break;
        }

        // Top bar
        Region topBar = new Region();
        topBar.setStyle("-fx-background-color: " + colorHex + "; -fx-pref-height: 8px;");

        // Content
        VBox content = new VBox();
        content.setSpacing(16);
        content.setStyle("-fx-padding: 24;");

        HBox topRow = new HBox();
        Label badge = new Label(threat.toUpperCase());
        badge.setStyle("-fx-background-color: " + colorHex + "20; -fx-text-fill: " + colorHex + "; -fx-font-size: 10px; -fx-font-weight: 900; -fx-padding: 4 8; -fx-background-radius: 16px; -fx-letter-spacing: 0.1em;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label timeLabel = new Label("Recent");
        timeLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #7b7b7a;");
        topRow.getChildren().addAll(badge, spacer, timeLabel);

        Label title = new Label(inc.getTitle());
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: 700; -fx-text-fill: #323233;");

        Label location = new Label("📍 " + (inc.getAddress() != null ? inc.getAddress() : "Unknown Location"));
        location.setStyle("-fx-font-size: 14px; -fx-text-fill: #5f5f5f;");

        HBox tags = new HBox();
        tags.setSpacing(8);
        Label scaleTag = new Label("Scale: " + (inc.getScale() != null ? inc.getScale() : "Unknown"));
        scaleTag.setStyle("-fx-background-color: #f0eded; -fx-text-fill: #5f5f5f; -fx-font-size: 12px; -fx-font-weight: 600; -fx-background-radius: 9999px; -fx-padding: 4 12px;");
        Label typeTag = new Label(inc.getType() != null ? inc.getType() : "General");
        typeTag.setStyle("-fx-background-color: #f0eded; -fx-text-fill: #5f5f5f; -fx-font-size: 12px; -fx-font-weight: 600; -fx-background-radius: 9999px; -fx-padding: 4 12px;");
        tags.getChildren().addAll(scaleTag, typeTag);

        content.getChildren().addAll(topRow, title, location, tags);
        card.getChildren().addAll(topBar, content);
        
        card.setOnMouseEntered(e -> card.setStyle("-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.12), 32, 0, 0, 8); -fx-cursor: hand;"));
        card.setOnMouseExited(e -> card.setStyle("-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 24, 0, 0, 4); -fx-cursor: hand;"));

        return card;
    }

    private VBox createPlaceholderCard() {
        VBox card = new VBox();
        card.getStyleClass().add("card");
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setStyle("-fx-overflow: hidden; -fx-opacity: 0.6; -fx-background-color: #f6f3f2;");
        
        Region topBar = new Region();
        topBar.setStyle("-fx-background-color: #d6d4d3; -fx-pref-height: 8px;");
        
        VBox content = new VBox();
        content.setSpacing(16);
        content.setStyle("-fx-padding: 24;");
        
        Region shim1 = new Region();
        shim1.setStyle("-fx-background-color: #e4e2e2; -fx-pref-height: 20px; -fx-pref-width: 60px; -fx-background-radius: 4;");
        Region shim2 = new Region();
        shim2.setStyle("-fx-background-color: #e4e2e2; -fx-pref-height: 24px; -fx-pref-width: 200px; -fx-background-radius: 4;");
        Region shim3 = new Region();
        shim3.setStyle("-fx-background-color: #e4e2e2; -fx-pref-height: 16px; -fx-pref-width: 150px; -fx-background-radius: 4;");
        
        content.getChildren().addAll(shim1, shim2, shim3);
        card.getChildren().addAll(topBar, content);
        return card;
    }

    @FXML void handleLogout() {
        SessionManager.logout();
        SceneManager.navigateTo("login.fxml");
    }

    @FXML void navDashboard() {
        // already here
    }

    @FXML void navReport() {
        SceneManager.navigateTo("report.fxml");
    }

    @FXML void navRouteFinder() {
        SceneManager.navigateTo("navigator.fxml");
    }

    @FXML void navMyReports() {
        SceneManager.navigateTo("my_reports.fxml");
    }

    private void setupMap(List<Incident> incidents) {
        WebEngine engine = dashboardMap.getEngine();
        engine.load(getClass().getResource("/map.html").toExternalForm());
        engine.getLoadWorker().stateProperty().addListener((obs, o, n) -> {
            if (n == javafx.concurrent.Worker.State.SUCCEEDED) {
                engine.executeScript("initNavigatorMap();");
                for (Incident inc : incidents) {
                    if (inc.getLat() != 0.0 && inc.getLng() != 0.0) {
                        String title = inc.getTitle() != null ? inc.getTitle().replace("'", "\\'") : "Incident";
                        String threat = inc.getThreatLevel() != null ? inc.getThreatLevel() : "Low";
                        double radius = inc.getRadiusMeters();
                        String script = String.format("addIncidentMarker('%s', %s, %s, '%s', '%s', %s);",
                                inc.getId(), inc.getLat(), inc.getLng(), title, threat, radius);
                        engine.executeScript(script);
                    }
                }
            }
        });
    }

    private static class DashboardData {
        int incidentCount;
        int routeCount;
        List<Incident> recent;
        List<Incident> allIncidents;
    }
}
