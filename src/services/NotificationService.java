package services;

import javafx.application.Platform;
import javafx.scene.control.Alert;

public class NotificationService {

    public void showSuccess(String message) {
        showAlert(Alert.AlertType.INFORMATION, "Success", message);
    }

    public void showError(String message) {
        showAlert(Alert.AlertType.ERROR, "Error", message);
    }

    public void showWarning(String message) {
        showAlert(Alert.AlertType.WARNING, "Warning", message);
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(type);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.show();
        });
    }
}

