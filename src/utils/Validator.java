package utils;

import javafx.scene.control.ComboBox;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import services.NotificationService;

public class Validator {

    private static final NotificationService notifier = new NotificationService();

    public static boolean validateIncidentForm(TextField title,
                                              ComboBox<String> type,
                                              ComboBox<String> scale,
                                              ComboBox<String> threat,
                                              TextArea description,
                                              Double lat,
                                              Double lng) {
        if (title.getText() == null || title.getText().isBlank()) {
            notifier.showError("Incident title is required.");
            return false;
        }
        if (type.getValue() == null) {
            notifier.showError("Incident type is required.");
            return false;
        }
        if (scale.getValue() == null) {
            notifier.showError("Scale / affected radius is required.");
            return false;
        }
        if (threat.getValue() == null) {
            notifier.showError("Life threatening level is required.");
            return false;
        }
        if (description.getText() == null || description.getText().isBlank()) {
            notifier.showError("Description is required.");
            return false;
        }
        if (lat == null || lng == null) {
            notifier.showError("Please set the location (via address or map click).");
            return false;
        }
        return true;
    }
}

