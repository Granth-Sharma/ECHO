import javafx.application.Application;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import services.DatabaseService;
import utils.SceneManager;

public class Main extends Application {

    @Override
    public void start(Stage stage) {
        SceneManager.setStage(stage);
        
        try {
            DatabaseService.initialize();
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Fatal Error");
            alert.setHeaderText("Database initialization failed.");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
            System.exit(1);
        }
        
        stage.setTitle("ECHO — Emergency Coordination & Humanitarian Operations");
        stage.setMinWidth(1280);
        stage.setMinHeight(800);
        
        SceneManager.navigateTo("login.fxml");
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
