package controllers;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;

import java.io.IOException;

public class MainController {

    @FXML
    private BorderPane root;
    @FXML
    private StackPane contentPane;
    @FXML
    private Button reportButton;
    @FXML
    private Button navigatorButton;

    public void initialize() throws IOException {
        loadView("/views/report.fxml");
    }

    @FXML
    private void onReportClicked() throws IOException {
        loadView("/views/report.fxml");
    }

    @FXML
    private void onNavigatorClicked() throws IOException {
        loadView("/views/navigator.fxml");
    }

    private void loadView(String fxmlPath) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
        Node node = loader.load();
        contentPane.getChildren().setAll(node);
    }
}

