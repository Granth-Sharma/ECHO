package controllers;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import models.Incident;
import models.Location;
import services.GeocodingService;
import services.IncidentStorageService;
import services.NotificationService;

import utils.SceneManager;
import utils.SessionManager;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ReportIncidentController {

    @FXML private VBox root;
    @FXML private ScrollPane mainScrollPane;
    @FXML private Button themeToggleBtn;
    @FXML private MenuButton userMenuBtn;
    @FXML private TextField titleField;
    @FXML private ComboBox<String> typeCombo;
    @FXML private ToggleButton scaleLocal, scaleMod, scaleLarge, scaleCat;
    @FXML private ToggleButton threatLow, threatMod, threatHigh, threatCrit;
    @FXML private TextArea descriptionArea;
    @FXML private TextField addressField;
    @FXML private TextField reporterField;
    @FXML private TextField contactField;
    @FXML private TextField additionalContactField;
    @FXML private Label timestampLabel;
    @FXML private Button geocodeButton;
    @FXML private Button submitButton;
    @FXML private WebView miniMapView;

    private ToggleGroup scaleGroup;
    private ToggleGroup threatGroup;

    private GeocodingService geocodingService;
    private IncidentStorageService storageService;
    private NotificationService notificationService;

    private Double selectedLat;
    private Double selectedLng;
    private ReportMapBridge mapBridge = new ReportMapBridge();

    public void initialize() {
        if (!SessionManager.isLoggedIn()) {
            Platform.runLater(() -> SceneManager.navigateTo("login.fxml"));
            return;
        }

        userMenuBtn.setText(SessionManager.getCurrentUser().getFullName());

        geocodingService = new GeocodingService();
        storageService = new IncidentStorageService();
        notificationService = new NotificationService();

        setupToggleGroups();
        
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        timestampLabel.setText(LocalDateTime.now().format(dtf));

        reporterField.setText(SessionManager.getCurrentUser().getFullName());
        
        String userMobile = SessionManager.getCurrentUser().getMobile();
        contactField.setText(userMobile != null ? userMobile : "");
        contactField.setTextFormatter(new TextFormatter<>(change -> {
            if (change.getText().matches("[0-9\\+\\-\\s()]*")) {
                return change;
            }
            return null;
        }));
        
        SceneManager.enhanceScrollSpeed(mainScrollPane);
        updateThemeButton();
        
        setupMiniMap();
    }

    @FXML
    void navThemeToggle() {
        SceneManager.toggleDarkMode(root);
        updateThemeButton();
    }

    private void updateThemeButton() {
        themeToggleBtn.setText(SceneManager.isDarkMode() ? "☀️" : "🌙");
    }

    private void setupToggleGroups() {
        scaleGroup = new ToggleGroup();
        scaleLocal.setToggleGroup(scaleGroup);
        scaleMod.setToggleGroup(scaleGroup);
        scaleLarge.setToggleGroup(scaleGroup);
        scaleCat.setToggleGroup(scaleGroup);
        scaleMod.setSelected(true);

        threatGroup = new ToggleGroup();
        threatLow.setToggleGroup(threatGroup);
        threatMod.setToggleGroup(threatGroup);
        threatHigh.setToggleGroup(threatGroup);
        threatCrit.setToggleGroup(threatGroup);
        threatCrit.setSelected(true);
    }

    public class ReportMapBridge {
        public void onMapClicked(double lat, double lng) {
            selectedLat = lat;
            selectedLng = lng;
            Platform.runLater(() -> {
                addressField.setText(String.format("%.5f, %.5f", lat, lng));
            });
        }
    }

    private void setupMiniMap() {
        WebEngine engine = miniMapView.getEngine();
        engine.load(getClass().getResource("/map.html").toExternalForm());
        engine.getLoadWorker().stateProperty().addListener((obs, o, n) -> {
            if (n == javafx.concurrent.Worker.State.SUCCEEDED) {
                netscape.javascript.JSObject window = (netscape.javascript.JSObject) engine.executeScript("window");
                window.setMember("javaReportBridge", mapBridge);
                engine.executeScript("initMiniMap()");
            }
        });
    }

    @FXML
    private void onGeocode(ActionEvent event) {
        String address = addressField.getText();
        if (address == null || address.isBlank()) {
            notificationService.showError("Please enter an address to geocode.");
            return;
        }

        geocodeButton.setText("...");
        geocodeButton.setDisable(true);

        Task<Location> task = new Task<>() {
            @Override
            protected Location call() {
                return geocodingService.geocode(address);
            }
        };

        task.setOnSucceeded(e -> {
            geocodeButton.setText("LOCATE");
            geocodeButton.setDisable(false);
            Location loc = task.getValue();
            if (loc == null) {
                notificationService.showError("Unable to locate the address. Please refine it.");
                return;
            }
            selectedLat = loc.getLat();
            selectedLng = loc.getLng();
            WebEngine engine = miniMapView.getEngine();
            engine.executeScript("panToLocation(" + selectedLat + "," + selectedLng + ");");
        });

        task.setOnFailed(e -> {
            geocodeButton.setText("LOCATE");
            geocodeButton.setDisable(false);
            notificationService.showError("Error during geocoding. Check your internet connection.");
        });

        new Thread(task).start();
    }

    @FXML
    private void onSubmit(ActionEvent event) {
        String title = titleField.getText();
        String type = typeCombo.getValue();
        String scale = ((ToggleButton) scaleGroup.getSelectedToggle()).getText();
        String threat = ((ToggleButton) threatGroup.getSelectedToggle()).getText();
        String desc = descriptionArea.getText();

        if (title == null || title.isBlank() || type == null || desc == null || desc.isBlank() || selectedLat == null || selectedLng == null) {
            notificationService.showError("Please fill all required fields and set a location on the map.");
            return;
        }

        submitButton.setText("SUBMITTING...");
        submitButton.setDisable(true);

        Incident incident = new Incident();
        incident.setTitle(title);
        incident.setType(type);
        incident.setScale(scale);
        incident.setThreatLevel(threat);
        incident.setDescription(desc);
        incident.setAddress(addressField.getText());
        incident.setLat(selectedLat);
        incident.setLng(selectedLng);
        incident.setReporterName(reporterField.getText());
        incident.setContact(contactField.getText());
        incident.setAdditionalContactInfo(additionalContactField.getText());

        Task<Void> saveTask = new Task<>() {
            @Override
            protected Void call() throws Exception {
                storageService.saveIncident(incident);
                return null;
            }
        };

        saveTask.setOnSucceeded(e -> {
            submitButton.setText("SUBMIT REPORT");
            submitButton.setDisable(false);
            notificationService.showSuccess("Incident reported successfully.");
            clearForm();
        });

        saveTask.setOnFailed(e -> {
            submitButton.setText("SUBMIT REPORT");
            submitButton.setDisable(false);
            notificationService.showError("Failed to save incident: " + saveTask.getException().getMessage());
        });

        new Thread(saveTask).start();
    }

    private void clearForm() {
        titleField.clear();
        typeCombo.getSelectionModel().clearSelection();
        scaleLocal.setSelected(true);
        threatLow.setSelected(true);
        descriptionArea.clear();
        addressField.clear();
        contactField.clear();
        additionalContactField.clear();
        selectedLat = null;
        selectedLng = null;
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        timestampLabel.setText(LocalDateTime.now().format(dtf));
    }

    @FXML void handleLogout(ActionEvent event) {
        SessionManager.logout();
        SceneManager.navigateTo("login.fxml");
    }

    @FXML void navDashboard() { SceneManager.navigateTo("dashboard.fxml"); }
    @FXML void navReport() { /* already here */ }
    @FXML void navRouteFinder() { SceneManager.navigateTo("navigator.fxml"); }
    @FXML void navMyReports() { SceneManager.navigateTo("my_reports.fxml"); }
}

