package org.example.clientsevermsgexample;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Label;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;

public class MainController implements AutoCloseable {
    private static final String ALEX = "Alex";
    private static final String JORDAN = "Jordan";

    @FXML private VBox alexMessages;
    @FXML private VBox jordanMessages;
    @FXML private ScrollPane alexScroll;
    @FXML private ScrollPane jordanScroll;
    @FXML private TextField alexInput;
    @FXML private TextField jordanInput;
    @FXML private Label connectionStatus;
    @FXML private TabPane mainTabs;
    @FXML private TextField testHost;
    @FXML private ComboBox<String> testPort;
    @FXML private TextArea portResults;
    @FXML private TextArea serverLog;
    @FXML private TextArea clientMessage;
    @FXML private Label clientResult;
    @FXML private ImageView alexAvatarImage;
    @FXML private ImageView jordanAvatarImage;

    private ChatConnection alexConnection;
    private ChatConnection jordanConnection;
    private ChatConnection clientServerConnection;

    @FXML
    private void initialize() {
        setAvatarImage(alexAvatarImage, "alex-avatar.png");
        setAvatarImage(jordanAvatarImage, "jordan-avatar.png");
    }

    private void setAvatarImage(ImageView view, String resourceName) {
        Image image = new Image(getClass().getResource(resourceName).toExternalForm(), false);
        double side = Math.min(image.getWidth(), image.getHeight());
        double x = (image.getWidth() - side) / 2.0;
        double y = (image.getHeight() - side) / 2.0;
        view.setImage(image);
        view.setViewport(new Rectangle2D(x, y, side, side));
    }

    public void connectToServer(int port) {
        try {
            alexConnection = new ChatConnection(port, this::showMessage, this::showConnectionStatus);
            // Both chat sockets receive each broadcast, but the shared UI should render it once.
            jordanConnection = new ChatConnection(port, ignored -> { }, this::showConnectionStatus);
            clientServerConnection = new ChatConnection(port, this::showServerReceivedMessage,
                    this::showConnectionStatus);
            testPort.getItems().addAll("7", "13", "21", "23", "71", "80", "119", "161", "6666");
            testPort.setValue(Integer.toString(port));
            mainTabs.getSelectionModel().select(2);
            showConnectionStatus("Connected to localhost:" + port);
            appendServerLog("Server started on 127.0.0.1:" + port);
            addSystemMessage("Both chat panels are connected locally. Send a message from either side.");
        } catch (IOException e) {
            close();
            showConnectionStatus("Could not connect to the local chat server");
            addSystemMessage("Connection failed: " + e.getMessage());
        }
    }

    @FXML
    private void sendAlexMessage() {
        sendMessage(ALEX, alexInput, alexConnection);
    }

    @FXML
    private void sendJordanMessage() {
        sendMessage(JORDAN, jordanInput, jordanConnection);
    }

    private void sendMessage(String sender, TextField input, ChatConnection connection) {
        String text = input.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        if (connection == null) {
            showConnectionStatus("Chat is not connected");
            return;
        }

        try {
            connection.send(sender, text);
            input.clear();
        } catch (IOException e) {
            showConnectionStatus("Message could not be sent");
            addSystemMessage("Send failed: " + e.getMessage());
        }
    }

    @FXML
    private void checkPort() {
        String host = testHost.getText().trim();
        String selectedPort = testPort.getEditor().getText().trim();
        if (host.isEmpty() || selectedPort.isEmpty()) {
            appendPortResult("Enter a host and port first.");
            return;
        }
        final int port;
        try {
            port = Integer.parseInt(selectedPort);
            if (port < 1 || port > 65535) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            appendPortResult("Enter a valid port from 1 to 65535.");
            return;
        }
        appendPortResult("Checking " + host + ":" + port + "…");
        Thread.ofVirtual().start(() -> {
            try (Socket socket = new Socket()) {
                InetAddress address = InetAddress.getByName(host);
                if (!address.isLoopbackAddress()) {
                    appendPortResult("Localhost only: use localhost or a loopback address (127.0.0.1 / ::1).");
                    return;
                }
                socket.connect(new InetSocketAddress(address, port), 1500);
                appendPortResult(address.getHostAddress() + " is accepting TCP connections on port " + port + ".");
            } catch (IOException e) {
                appendPortResult("Could not connect to " + host + ":" + port + " (" + e.getMessage() + ").");
            }
        });
    }

    @FXML
    private void clearPortResults() {
        portResults.clear();
        testHost.clear();
        testPort.getEditor().clear();
    }

    @FXML
    private void sendClientMessage() {
        String message = clientMessage.getText().trim();
        if (message.isEmpty()) return;
        if (clientServerConnection == null) {
            clientResult.setText("Not connected");
            return;
        }
        try {
            clientServerConnection.send("Client", message);
            clientMessage.clear();
            clientResult.setText("Sent to localhost server");
        } catch (IOException e) {
            clientResult.setText("Send failed: " + e.getMessage());
        }
    }

    private void showServerReceivedMessage(ChatMessage message) {
        Platform.runLater(() -> appendServerLog("Received from " + message.sender() + ": " + message.text()));
    }

    private void appendServerLog(String message) {
        if (serverLog != null) serverLog.appendText(message + "\n");
    }

    private void appendPortResult(String message) {
        Platform.runLater(() -> portResults.appendText(message + "\n"));
    }

    private void showMessage(ChatMessage message) {
        Platform.runLater(() -> {
            addMessage(alexMessages, alexScroll, message, ALEX);
            addMessage(jordanMessages, jordanScroll, message, JORDAN);
        });
    }

    private void addMessage(VBox messageList, ScrollPane scroll, ChatMessage message, String currentUser) {
        boolean mine = message.sender().equals(currentUser);
        Label sender = new Label(mine ? "You" : message.sender());
        sender.getStyleClass().add("message-sender");

        Label body = new Label(message.text());
        body.setWrapText(true);
        body.setMaxWidth(340);
        body.getStyleClass().add("message-text");

        VBox bubble = new VBox(4, sender, body);
        bubble.getStyleClass().addAll("message-bubble", mine ? "message-mine" : "message-theirs");

        HBox row = new HBox(bubble);
        row.setAlignment(mine ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        row.getStyleClass().add("message-row");
        messageList.getChildren().add(row);
        scroll.layout();
        scroll.setVvalue(1.0);
    }

    private void addSystemMessage(String text) {
        Label note = new Label(text);
        note.setWrapText(true);
        note.getStyleClass().add("system-note");
        HBox row = new HBox(note);
        row.setAlignment(Pos.CENTER);
        row.getStyleClass().add("message-row");
        alexMessages.getChildren().add(row);
        jordanMessages.getChildren().add(rowCopy(text));
    }

    private HBox rowCopy(String text) {
        Label note = new Label(text);
        note.setWrapText(true);
        note.getStyleClass().add("system-note");
        HBox row = new HBox(note);
        row.setAlignment(Pos.CENTER);
        row.getStyleClass().add("message-row");
        return row;
    }

    private void showConnectionStatus(String text) {
        Platform.runLater(() -> connectionStatus.setText(text));
    }

    @Override
    public void close() {
        if (alexConnection != null) {
            alexConnection.close();
            alexConnection = null;
        }
        if (jordanConnection != null) {
            jordanConnection.close();
            jordanConnection = null;
        }
        if (clientServerConnection != null) {
            clientServerConnection.close();
            clientServerConnection = null;
        }
    }
}
