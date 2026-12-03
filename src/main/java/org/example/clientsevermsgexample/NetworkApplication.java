package org.example.clientsevermsgexample;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

import java.io.IOException;

public class NetworkApplication extends Application {
    private static final int PORT = 6666;
    private LocalChatServer server;
    private MainController controller;

    @Override
    public void start(Stage stage) throws IOException {
        server = new LocalChatServer(PORT);
        try {
            server.start();
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Local chat could not start");
            alert.setHeaderText("Port " + PORT + " is unavailable");
            alert.setContentText("Close the application using this port and try again.\n\n" + e.getMessage());
            alert.showAndWait();
            server.close();
            return;
        }

        FXMLLoader loader = new FXMLLoader(NetworkApplication.class.getResource("main_form.fxml"));
        Scene scene = new Scene(loader.load(), 1280, 820);
        scene.getStylesheets().add(NetworkApplication.class.getResource("chat.css").toExternalForm());
        controller = loader.getController();
        controller.connectToServer(server.port());

        stage.setTitle("LOOP | Local Networking Workspace");
        stage.setMinWidth(980);
        stage.setMinHeight(680);
        stage.setScene(scene);
        stage.setOnCloseRequest(event -> closeConnections());
        stage.show();
    }

    @Override
    public void stop() {
        closeConnections();
    }

    private void closeConnections() {
        if (controller != null) {
            controller.close();
        }
        if (server != null) {
            server.close();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
