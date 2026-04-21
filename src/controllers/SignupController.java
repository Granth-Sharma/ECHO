package controllers;

import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import services.UserService;
import utils.SceneManager;

public class SignupController {

    @FXML private TextField fullNameField;
    @FXML private Label fullNameError;
    @FXML private TextField mobileField;
    @FXML private Label mobileError;
    @FXML private TextField emailField;
    @FXML private Label emailError;
    @FXML private PasswordField passwordField;
    @FXML private Label passwordError;
    @FXML private PasswordField confirmField;
    @FXML private Label confirmError;

    @FXML private Region strengthBarFill;
    @FXML private Label strengthLabel;
    @FXML private Button createAccountBtn;

    @FXML
    public void initialize() {
        // Initially hide strength bar
        strengthBarFill.getParent().setVisible(false);
        strengthLabel.setVisible(false);

        passwordField.textProperty().addListener((obs, oldText, newText) -> {
            updatePasswordStrength(newText);
        });
    }

    private void updatePasswordStrength(String text) {
        if (text == null || text.isEmpty()) {
            strengthBarFill.getParent().setVisible(false);
            strengthLabel.setVisible(false);
            return;
        }

        strengthBarFill.getParent().setVisible(true);
        strengthLabel.setVisible(true);

        boolean hasSpecial = text.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?].*");
        int length = text.length();

        // 100% width is visually handled by binding or fixed max relative to parent, 
        // since it's a Region in a StackPane we'll use percent widths.
        // Wait, standard JavaFX bindings for percent width:
        // Actually, easiest is just setting a wide style or translating. 
        // But since we use max width, let's just set the style width or scaleX.
        // The Prompt says: 25%, 50%, 75%, 100%
        
        strengthBarFill.setStyle("-fx-background-radius: 9999px; -fx-pref-height: 4px;");

        Region parent = (Region) strengthBarFill.getParent();

        if (length <= 5) {
            strengthBarFill.maxWidthProperty().bind(parent.widthProperty().multiply(0.25));
            strengthBarFill.setStyle(strengthBarFill.getStyle() + " -fx-background-color: #ef4444;");
            strengthLabel.setText("WEAK");
            strengthLabel.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #ef4444; -fx-letter-spacing: 0.1em;");
        } else if (length >= 6 && !hasSpecial) {
            strengthBarFill.maxWidthProperty().bind(parent.widthProperty().multiply(0.50));
            strengthBarFill.setStyle(strengthBarFill.getStyle() + " -fx-background-color: #f97316;");
            strengthLabel.setText("FAIR");
            strengthLabel.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #f97316; -fx-letter-spacing: 0.1em;");
        } else if (length >= 6 && length < 10 && hasSpecial) {
            strengthBarFill.maxWidthProperty().bind(parent.widthProperty().multiply(0.75));
            strengthBarFill.setStyle(strengthBarFill.getStyle() + " -fx-background-color: #84cc16;");
            strengthLabel.setText("GOOD");
            strengthLabel.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #84cc16; -fx-letter-spacing: 0.1em;");
        } else if (length >= 10 && hasSpecial) {
            strengthBarFill.maxWidthProperty().bind(parent.widthProperty().multiply(1.0));
            strengthBarFill.setStyle(strengthBarFill.getStyle() + " -fx-background-color: #22c55e;");
            strengthLabel.setText("STRONG");
            strengthLabel.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #22c55e; -fx-letter-spacing: 0.1em;");
        }
    }

    private void showError(Label label, String message) {
        label.setText(message);
        label.setVisible(true);
        label.setManaged(true);
    }

    private void hideErrors() {
        Label[] errs = {fullNameError, mobileError, emailError, passwordError, confirmError};
        for (Label l : errs) {
            l.setVisible(false);
            l.setManaged(false);
        }
    }

    @FXML
    void handleCreateAccount(ActionEvent event) {
        hideErrors();
        boolean hasError = false;

        String fullName = fullNameField.getText().trim();
        String mobile = mobileField.getText().trim();
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        String confirm = confirmField.getText();

        if (fullName.isEmpty()) {
            showError(fullNameError, "Full name is required.");
            hasError = true;
        }

        if (mobile.isEmpty()) {
            showError(mobileError, "Mobile number is required.");
            hasError = true;
        }

        if (email.isEmpty() || !email.contains("@")) {
            showError(emailError, "Enter a valid email address.");
            hasError = true;
        }

        if (password.length() < 6) {
            showError(passwordError, "Password must be at least 6 characters.");
            hasError = true;
        } else if (!password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?].*")) {
            showError(passwordError, "Password must include at least one special character.");
            hasError = true;
        }

        if (!password.equals(confirm)) {
            showError(confirmError, "Passwords do not match.");
            hasError = true;
        }

        if (hasError) return;

        createAccountBtn.setText("...");
        setFormDisable(true);

        Task<Void> registerTask = new Task<>() {
            @Override
            protected Void call() throws Exception {
                UserService.registerUser(fullName, mobile, email, password);
                return null;
            }
        };

        registerTask.setOnSucceeded(e -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setHeaderText("Account Created");
            alert.setContentText("Account created. Please sign in.");
            alert.showAndWait();
            SceneManager.navigateTo("login.fxml");
        });

        registerTask.setOnFailed(e -> {
            createAccountBtn.setText("Create Account");
            setFormDisable(false);
            Throwable ex = registerTask.getException();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setHeaderText("Registration Failed");
            alert.setContentText(ex != null ? ex.getMessage() : "Unknown error");
            alert.showAndWait();
        });

        new Thread(registerTask).start();
    }

    private void setFormDisable(boolean disable) {
        fullNameField.setDisable(disable);
        mobileField.setDisable(disable);
        emailField.setDisable(disable);
        passwordField.setDisable(disable);
        confirmField.setDisable(disable);
        createAccountBtn.setDisable(disable);
    }

    @FXML
    void handleSignInLink(MouseEvent event) {
        SceneManager.navigateTo("login.fxml");
    }
}
