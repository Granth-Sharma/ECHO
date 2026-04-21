package controllers;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import models.Incident;
import models.Location;
import models.Route;
import netscape.javascript.JSObject;
import services.*;
import utils.SceneManager;
import utils.SessionManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.List;

public class EvacuationNavigatorController {

    @FXML private VBox root;
    @FXML private Button themeToggleBtn;
    @FXML private MenuButton userMenuBtn;
    @FXML private WebView mapView;
    @FXML private ProgressIndicator loadingIndicator;
    @FXML private Label originLabelOverlay;
    @FXML private Label destLabelOverlay;
    @FXML private Label distLabelOverlay;
    @FXML private Label timeLabelOverlay;
    @FXML private TextField originField;
    @FXML private TextField destinationField;
    @FXML private Button calcButton;
    @FXML private ListView<Incident> incidentsListView;

    private GeocodingService geocodingService;
    private RoutingService routingService;
    private IncidentStorageService storageService;
    private IncidentSafetyChecker safetyChecker;
    private NotificationService notificationService;

    private Location originLoc;
    private Location destLoc;
    private List<Incident> incidents;

    public void initialize() {
        if (!SessionManager.isLoggedIn()) {
            Platform.runLater(() -> SceneManager.navigateTo("login.fxml"));
            return;
        }

        userMenuBtn.setText(SessionManager.getCurrentUser().getFullName());
        updateThemeButton();

        geocodingService = new GeocodingService();
        routingService = new RoutingService();
        storageService = new IncidentStorageService();
        safetyChecker = new IncidentSafetyChecker();
        notificationService = new NotificationService();

        incidentsListView.setCellFactory(param -> new IncidentListCell());
        incidentsListView.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null) {
                panToIncident(newSel);
            }
        });

        loadIncidents();
        setupMap();
    }

    private void loadIncidents() {
        // Fetch background
        Task<List<Incident>> task = new Task<>() {
            @Override
            protected List<Incident> call() throws Exception {
                return storageService.loadIncidents(); // Already uses DB and current user
            }
        };
        task.setOnSucceeded(e -> {
            incidents = task.getValue();
            incidentsListView.getItems().setAll(incidents);
            addMarkersToMap();
        });
        new Thread(task).start();
    }

    @FXML
    void navThemeToggle() {
        SceneManager.toggleDarkMode(root);
        updateThemeButton();
    }

    private void updateThemeButton() {
        themeToggleBtn.setText(SceneManager.isDarkMode() ? "☀️" : "🌙");
    }

    private void setupMap() {
        WebEngine engine = mapView.getEngine();
        engine.load(getClass().getResource("/map.html").toExternalForm());
        engine.getLoadWorker().stateProperty().addListener((obs, o, n) -> {
            if (n == javafx.concurrent.Worker.State.SUCCEEDED) {
                JSObject window = (JSObject) engine.executeScript("window");
                window.setMember("javaNavBridge", new MapBridge());
                engine.executeScript("initNavigatorMap()");
                if (incidents != null) {
                    addMarkersToMap();
                }
            }
        });
    }

    private void addMarkersToMap() {
        WebEngine engine = mapView.getEngine();
        for (Incident inc : incidents) {
            String script = String.format(
                    "addIncidentMarker('%s', %f, %f, '%s', '%s', %f);",
                    inc.getId(), inc.getLat(), inc.getLng(),
                    inc.getTitle().replace("'", "\\'"),
                    inc.getThreatLevel(), inc.getRadiusMeters()
            );
            engine.executeScript(script);
        }
    }

    private void panToIncident(Incident incident) {
        WebEngine engine = mapView.getEngine();
        engine.executeScript("panToLocation(" + incident.getLat() + "," + incident.getLng() + ");");
    }

    public class MapBridge {
        public void onMarkerClicked(String id) { }
        public void onCurrentLocationDetected(double lat, double lng) { }
    }

    @FXML
    private void handleCalculateRoute(ActionEvent event) {
        String originText = originField.getText().trim();
        String destText = destinationField.getText().trim();

        if (originText.isEmpty() || destText.isEmpty()) {
            notificationService.showError("Origin and Destination are required.");
            return;
        }

        calcButton.setText("CALCULATING...");
        calcButton.setDisable(true);
        loadingIndicator.setVisible(true);

        Task<Route> task = new Task<>() {
            @Override
            protected Route call() throws Exception {
                originLoc = geocodingService.geocode(originText);
                if (originLoc == null) throw new Exception("Failed to geocode origin.");

                destLoc = geocodingService.geocode(destText);
                if (destLoc == null) throw new Exception("Failed to geocode destination.");

                Route route = routingService.getRoute(originLoc, destLoc, incidents);
                if (route == null) throw new Exception("Failed to find a route.");
                
                safetyChecker.evaluateRouteSafety(route, incidents);
                
                // Save to database
                if (SessionManager.getCurrentUser() != null) {
                    try (Connection conn = DatabaseService.getConnection()) {
                        String sql = "INSERT INTO routes (user_id, origin, destination, origin_lat, origin_lng, dest_lat, dest_lng) VALUES (?, ?, ?, ?, ?, ?, ?)";
                        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                            stmt.setInt(1, SessionManager.getCurrentUser().getId());
                            stmt.setString(2, originText);
                            stmt.setString(3, destText);
                            stmt.setDouble(4, originLoc.getLat());
                            stmt.setDouble(5, originLoc.getLng());
                            stmt.setDouble(6, destLoc.getLat());
                            stmt.setDouble(7, destLoc.getLng());
                            stmt.executeUpdate();
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace(); // Optional fallback logging
                    }
                }

                return route;
            }
        };

        task.setOnSucceeded(e -> {
            calcButton.setText("CALCULATE SAFE ROUTE");
            calcButton.setDisable(false);
            loadingIndicator.setVisible(false);
            
            Route route = task.getValue();
            renderRoute(route, originText, destText);
        });

        task.setOnFailed(e -> {
            calcButton.setText("CALCULATE SAFE ROUTE");
            calcButton.setDisable(false);
            loadingIndicator.setVisible(false);
            notificationService.showError("Error: " + task.getException().getMessage());
        });

        new Thread(task).start();
    }

    private void renderRoute(Route route, String originText, String destText) {
        WebEngine engine = mapView.getEngine();
        engine.executeScript("clearRoute();");
        String js = String.format("drawRoute(%s, %b);", route.getPolylineCoordsJson(), route.isSafe());
        engine.executeScript(js);

        originLabelOverlay.setText(originText);
        destLabelOverlay.setText(destText);
        
        distLabelOverlay.setText(String.format("%.1f km", route.getDistanceKm()));
        timeLabelOverlay.setText(String.format("%.0f min", route.getDurationMin()));

        if (!route.isSafe()) {
            notificationService.showWarning("Route passes near active danger zones. Proceed with extreme caution.");
        }
    }

    private static class IncidentListCell extends ListCell<Incident> {
        private final VBox container = new VBox();
        private final HBox headerRegion = new HBox();
        private final Label titleLabel = new Label();
        private final Label threatLabel = new Label();
        private final Button dropdownBtn = new Button("▼");
        private final VBox detailsBox = new VBox();
        
        private final Label descLabel = new Label();
        private final Label reporterLabel = new Label();
        private final Label contactLabel = new Label();
        private final Label altContactLabel = new Label();

        public IncidentListCell() {
            super();
            container.setSpacing(8);
            container.setStyle("-fx-padding: 12; -fx-background-color: #ffffff; -fx-border-color: rgba(178,178,177,0.20); -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8;");
            
            headerRegion.setSpacing(12);
            headerRegion.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            
            titleLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: 600; -fx-text-fill: #323233;");
            threatLabel.setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-padding: 4 8; -fx-background-radius: 9999px;");
            
            dropdownBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #5f5f5f; -fx-cursor: hand; -fx-padding: 0 4;");
            dropdownBtn.setOnAction(e -> {
                boolean isExpanded = detailsBox.isVisible();
                detailsBox.setVisible(!isExpanded);
                detailsBox.setManaged(!isExpanded);
                dropdownBtn.setText(isExpanded ? "▲" : "▼");
                e.consume(); // Prevent triggering selection randomly if only expanding
            });
            
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            
            headerRegion.getChildren().addAll(titleLabel, spacer, threatLabel, dropdownBtn);
            
            detailsBox.setSpacing(4);
            detailsBox.setVisible(false);
            detailsBox.setManaged(false);
            detailsBox.setStyle("-fx-padding: 8; -fx-background-color: #f6f3f2; -fx-background-radius: 4; -fx-border-color: #e4e2e2; -fx-border-width: 1; -fx-border-radius: 4;");
            
            descLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #5f5f5f; -fx-wrap-text: true;");
            reporterLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #323233; -fx-font-weight: 600;");
            contactLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #5f5f5f;");
            altContactLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #5f5f5f;");
            
            detailsBox.getChildren().addAll(reporterLabel, descLabel, contactLabel, altContactLabel);
            
            container.getChildren().addAll(headerRegion, detailsBox);
            
            container.setOnMouseEntered(e -> container.setStyle("-fx-padding: 12; -fx-background-color: #f6f3f2; -fx-border-color: rgba(178,178,177,0.40); -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8; -fx-cursor: hand;"));
            container.setOnMouseExited(e -> container.setStyle("-fx-padding: 12; -fx-background-color: #ffffff; -fx-border-color: rgba(178,178,177,0.20); -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8;"));
        }

        @Override
        protected void updateItem(Incident inc, boolean empty) {
            super.updateItem(inc, empty);
            if (empty || inc == null) {
                setGraphic(null);
            } else {
                titleLabel.setText(inc.getTitle());
                threatLabel.setText(inc.getThreatLevel() != null ? inc.getThreatLevel().toUpperCase() : "UNKNOWN");
                
                descLabel.setText("Desc: " + (inc.getDescription() != null && !inc.getDescription().isBlank() ? inc.getDescription() : "None"));
                reporterLabel.setText("Reporter: " + (inc.getReporterName() != null && !inc.getReporterName().isBlank() ? inc.getReporterName() : "Unknown"));
                contactLabel.setText("Phone: " + (inc.getContact() != null && !inc.getContact().isBlank() ? inc.getContact() : "-"));
                altContactLabel.setText("Alt Contact: " + (inc.getAdditionalContactInfo() != null && !inc.getAdditionalContactInfo().isBlank() ? inc.getAdditionalContactInfo() : "-"));
                
                String colorHex = "#006876";
                String threat = inc.getThreatLevel() != null ? inc.getThreatLevel() : "";
                switch (threat) {
                    case "Critical": colorHex = "#9f403d"; break;
                    case "High": colorHex = "#e05a00"; break;
                    case "Moderate": colorHex = "#fdc003"; break;
                }
                threatLabel.setStyle("-fx-background-color: " + colorHex + "20; -fx-text-fill: " + colorHex + "; -fx-font-size: 10px; -fx-font-weight: 700; -fx-padding: 4 8; -fx-background-radius: 9999px; -fx-letter-spacing: 0.1em;");
                
                setGraphic(container);
            }
            setStyle("-fx-background-color: transparent; -fx-padding: 4 0;");
        }
    }

    @FXML void handleLogout(ActionEvent event) {
        SessionManager.logout();
        SceneManager.navigateTo("login.fxml");
    }

    @FXML void navDashboard() { SceneManager.navigateTo("dashboard.fxml"); }
    @FXML void navReport() { SceneManager.navigateTo("report.fxml"); }
    @FXML void navRouteFinder() { /* already here */ }
    @FXML void navMyReports() { SceneManager.navigateTo("my_reports.fxml"); }
}
