package controllers;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import models.Incident;
import services.IncidentStorageService;
import services.NotificationService;
import utils.SceneManager;
import utils.SessionManager;

import java.util.List;
import java.util.Optional;

public class MyReportsController {

    @FXML private VBox root;
    @FXML private ScrollPane mainScrollPane;
    @FXML private Button themeToggleBtn;
    @FXML private MenuButton userMenuBtn;
    @FXML private TableView<Incident> reportsTable;
    @FXML private TableColumn<Incident, String> colTitle;
    @FXML private TableColumn<Incident, String> colType;
    @FXML private TableColumn<Incident, String> colScale;
    @FXML private TableColumn<Incident, String> colThreat;
    @FXML private TableColumn<Incident, String> colAddress;
    @FXML private TableColumn<Incident, Incident> colActions;

    private IncidentStorageService storageService;
    private NotificationService notificationService;
    private ObservableList<Incident> observableReports = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        if (!SessionManager.isLoggedIn()) {
            Platform.runLater(() -> SceneManager.navigateTo("login.fxml"));
            return;
        }

        userMenuBtn.setText(SessionManager.getCurrentUser().getFullName());
        storageService = new IncidentStorageService();
        notificationService = new NotificationService();

        SceneManager.enhanceScrollSpeed(mainScrollPane);
        updateThemeButton();

        setupTable();
        loadData();
    }

    @FXML
    void navThemeToggle() {
        SceneManager.toggleDarkMode(root);
        updateThemeButton();
    }

    private void updateThemeButton() {
        themeToggleBtn.setText(SceneManager.isDarkMode() ? "☀️" : "🌙");
    }

    private void setupTable() {
        colTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        colType.setCellValueFactory(new PropertyValueFactory<>("type"));
        colScale.setCellValueFactory(new PropertyValueFactory<>("scale"));
        colThreat.setCellValueFactory(new PropertyValueFactory<>("threatLevel"));
        colAddress.setCellValueFactory(new PropertyValueFactory<>("address"));

        colActions.setCellValueFactory(param -> new ReadOnlyObjectWrapper<>(param.getValue()));
        colActions.setCellFactory(param -> new TableCell<>() {
            private final Button deleteBtn = new Button("Delete");

            @Override
            protected void updateItem(Incident incident, boolean empty) {
                super.updateItem(incident, empty);
                if (empty || incident == null) {
                    setGraphic(null);
                    return;
                }

                deleteBtn.setStyle("-fx-background-color: #9f403d; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 4px; -fx-cursor: hand;");
                deleteBtn.setOnAction(event -> handleDelete(incident));

                HBox hBox = new HBox(8, deleteBtn);
                hBox.setAlignment(javafx.geometry.Pos.CENTER);
                setGraphic(hBox);
            }
        });

        reportsTable.setItems(observableReports);
        
        // Style the placeholder
        reportsTable.setPlaceholder(new Label("No incidents reported yet."));
    }

    private void loadData() {
        Task<List<Incident>> loadTask = new Task<>() {
            @Override
            protected List<Incident> call() {
                return storageService.loadUserIncidents();
            }
        };

        loadTask.setOnSucceeded(e -> {
            observableReports.setAll(loadTask.getValue());
        });

        loadTask.setOnFailed(e -> {
            notificationService.showError("Failed to load your reports.");
        });

        new Thread(loadTask).start();
    }

    private void handleDelete(Incident incident) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Deletion");
        alert.setHeaderText("Delete Incident: " + incident.getTitle());
        alert.setContentText("Are you sure you want to permanently delete this incident report? This action cannot be undone.");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            Task<Boolean> deleteTask = new Task<>() {
                @Override
                protected Boolean call() {
                    try {
                        storageService.deleteIncident(incident.getId());
                        return true;
                    } catch (Exception e) {
                        return false;
                    }
                }
            };

            deleteTask.setOnSucceeded(e -> {
                if (deleteTask.getValue()) {
                    observableReports.remove(incident);
                    notificationService.showSuccess("Incident deleted successfully.");
                } else {
                    notificationService.showError("Failed to delete incident.");
                }
            });

            new Thread(deleteTask).start();
        }
    }

    @FXML void handleLogout() {
        SessionManager.logout();
        SceneManager.navigateTo("login.fxml");
    }

    @FXML void navDashboard() { SceneManager.navigateTo("dashboard.fxml"); }
    @FXML void navReport() { SceneManager.navigateTo("report.fxml"); }
    @FXML void navRouteFinder() { SceneManager.navigateTo("navigator.fxml"); }
    @FXML void navMyReports() { /* already here */ }
}
