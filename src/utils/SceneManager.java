package utils;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ScrollPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class SceneManager {

    private static Stage primaryStage;
    private static boolean isDarkMode = false;

    public static void setStage(Stage stage) {
        primaryStage = stage;
    }

    public static boolean isDarkMode() {
        return isDarkMode;
    }

    public static void toggleDarkMode(Parent root) {
        isDarkMode = !isDarkMode;
        applyCurrentTheme(root);
    }

    public static void applyCurrentTheme(Parent root) {
        if (isDarkMode) {
            root.getStyleClass().add("dark-theme");
        } else {
            root.getStyleClass().remove("dark-theme");
        }
    }

    public static void enhanceScrollSpeed(ScrollPane scrollPane) {
        if (scrollPane == null) return;
        
        scrollPane.getContent().setOnScroll(scrollEvent -> {
            double deltaY = scrollEvent.getDeltaY() * 5; // 5x speed
            double height = scrollPane.getContent().getBoundsInLocal().getHeight();
            double vvalue = scrollPane.getVvalue();
            scrollPane.setVvalue(vvalue - deltaY / height);
        });
    }

    public static void navigateTo(String fxmlFileName) {
        if (primaryStage == null) {
            throw new IllegalStateException("Primary stage is not set.");
        }
        try {
            URL resource = SceneManager.class.getResource("/views/" + fxmlFileName);
            if (resource == null) {
                throw new IOException("Cannot find FXML file: /views/" + fxmlFileName);
            }
            FXMLLoader loader = new FXMLLoader(resource);
            Parent root = loader.load();
            applyCurrentTheme(root);
            
            Scene currentScene = primaryStage.getScene();
            if (currentScene == null) {
                currentScene = new Scene(root, 1280, 800);
                primaryStage.setScene(currentScene);
            } else {
                currentScene.setRoot(root);
            }
            
            URL css = SceneManager.class.getResource("/styles/main.css");
            if (css != null) {
                currentScene.getStylesheets().clear();
                currentScene.getStylesheets().add(css.toExternalForm());
            }
        } catch (IOException e) {
            e.printStackTrace();
            throw new RuntimeException("Failed to navigate to: " + fxmlFileName, e);
        }
    }
}
