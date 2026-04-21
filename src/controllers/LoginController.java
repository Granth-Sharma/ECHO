package controllers;

import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import models.User;
import services.UserService;
import utils.SceneManager;
import utils.SessionManager;

public class LoginController {

    @FXML private TextField emailField;
    @FXML private Label emailError;
    @FXML private PasswordField passwordField;
    @FXML private TextField passwordTextField;
    @FXML private Button togglePasswordBtn;
    @FXML private Label passwordError;
    @FXML private Button signInBtn;

    private boolean passwordVisible = false;

    @FXML
    public void initialize() {
        emailField.focusedProperty().addListener((obs, wasFocused, isNowFocused) -> {
            if (!isNowFocused && emailField.getText().trim().isEmpty()) {
                showError(emailError, "This field is required.");
            } else if (!isNowFocused) {
                emailError.setVisible(false);
                emailError.setManaged(false);
            }
        });

        passwordField.focusedProperty().addListener((obs, wasFocused, isNowFocused) -> validatePasswordBlur(isNowFocused));
        passwordTextField.focusedProperty().addListener((obs, wasFocused, isNowFocused) -> validatePasswordBlur(isNowFocused));
        
        // Sync text between hidden/visible fields
        passwordTextField.textProperty().bindBidirectional(passwordField.textProperty());
    }

    private void validatePasswordBlur(boolean isNowFocused) {
        if (!isNowFocused && passwordField.getText().trim().isEmpty()) {
            showError(passwordError, "This field is required.");
        } else if (!isNowFocused) {
            passwordError.setVisible(false);
            passwordError.setManaged(false);
        }
    }

    private void showError(Label label, String message) {
        label.setText(message);
        label.setVisible(true);
        label.setManaged(true);
    }

    @FXML
    void togglePasswordVisibility(ActionEvent event) {
        passwordVisible = !passwordVisible;
        if (passwordVisible) {
            passwordTextField.setVisible(true);
            passwordField.setVisible(false);
            togglePasswordBtn.setStyle("-fx-text-fill: #006876; -fx-background-color: transparent; -fx-cursor: hand;");
        } else {
            passwordTextField.setVisible(false);
            passwordField.setVisible(true);
            togglePasswordBtn.setStyle("-fx-text-fill: #7b7b7a; -fx-background-color: transparent; -fx-cursor: hand;");
        }
    }

    @FXML
    void handleSignIn(ActionEvent event) {
        String email = emailField.getText().trim();
        String password = passwordField.getText();

        boolean hasError = false;
        if (email.isEmpty() || !email.contains("@")) {
            showError(emailError, "Enter a valid email address.");
            hasError = true;
        } else {
            emailError.setVisible(false);
            emailError.setManaged(false);
        }

        if (password.isEmpty()) {
            showError(passwordError, "This field is required.");
            hasError = true;
        } else {
            passwordError.setVisible(false);
            passwordError.setManaged(false);
        }

        if (hasError) return;

        // UI Loading State
        signInBtn.setText("...");
        setFormDisable(true);

        Task<User> loginTask = new Task<>() {
            @Override
            protected User call() throws Exception {
                // Background execution
                return UserService.loginUser(email, password);
            }
        };

        loginTask.setOnSucceeded(e -> {
            User user = loginTask.getValue();
            SessionManager.setCurrentUser(user);
            SceneManager.navigateTo("dashboard.fxml");
        });

        loginTask.setOnFailed(e -> {
            signInBtn.setText("Sign In");
            setFormDisable(false);
            Throwable ex = loginTask.getException();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setHeaderText("Authentication Failed");
            alert.setContentText(ex != null ? ex.getMessage() : "Unknown error");
            alert.showAndWait();
        });

        new Thread(loginTask).start();
    }

    private void setFormDisable(boolean disable) {
        emailField.setDisable(disable);
        passwordField.setDisable(disable);
        passwordTextField.setDisable(disable);
        signInBtn.setDisable(disable);
        togglePasswordBtn.setDisable(disable);
    }

    @FXML
    void handleSignUpLink(MouseEvent event) {
        SceneManager.navigateTo("signup.fxml");
    }
}
