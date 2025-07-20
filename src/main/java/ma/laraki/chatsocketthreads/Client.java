package ma.laraki.chatsocketthreads;

// Client.java
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.*;
import java.net.Socket;
import java.net.UnknownHostException;

/**
 * A JavaFX chat client application that connects to a chat server,
 * sends messages, and displays received messages.
 */
public class Client extends Application {

    private static final String SERVER_IP = "localhost"; // Server IP address (use "localhost" for local testing)
    private static final int SERVER_PORT = 12345; // Server port number

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;

    private TextArea chatArea; // Displays chat messages
    private TextField messageField; // Input field for messages
    private TextField nameField; // Input field for user's name
    private Button sendButton;
    private Button connectButton;

    private String userName; // Stores the user's chosen name

    public static void main(String[] args) {
        launch(args); // Launch the JavaFX application
    }

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("JavaFX Chat Client");

        // --- UI Setup ---
        chatArea = new TextArea();
        chatArea.setEditable(false); // Make chat area read-only
        chatArea.setWrapText(true); // Wrap text within the chat area
        chatArea.setPrefHeight(400); // Set preferred height

        nameField = new TextField();
        nameField.setPromptText("Enter your name");
        nameField.setPrefWidth(150); // Set preferred width for name field

        messageField = new TextField();
        messageField.setPromptText("Type your message...");
        messageField.setDisable(true); // Disable message field until connected
        messageField.setOnAction(e -> sendMessage()); // Send message on Enter key press

        sendButton = new Button("Send");
        sendButton.setDisable(true); // Disable send button until connected
        sendButton.setOnAction(e -> sendMessage());

        connectButton = new Button("Connect");
        connectButton.setOnAction(e -> connectToServer());

        HBox nameBox = new HBox(10); // Spacing between elements
        nameBox.setAlignment(Pos.CENTER_LEFT);
        nameBox.setPadding(new Insets(10));
        nameBox.getChildren().addAll(new Label("Your Name:"), nameField, connectButton);

        HBox messageBox = new HBox(10);
        messageBox.setAlignment(Pos.CENTER_LEFT);
        messageBox.setPadding(new Insets(10));
        messageBox.getChildren().addAll(messageField, sendButton);
        HBox.setHgrow(messageField, Priority.ALWAYS); // Allow message field to grow horizontally

        VBox root = new VBox(10);
        root.setPadding(new Insets(10));
        root.getChildren().addAll(nameBox, new Separator(), new ScrollPane(chatArea), messageBox); // Add ScrollPane for chatArea

        BorderPane mainLayout = new BorderPane();
        mainLayout.setCenter(root);

        Scene scene = new Scene(mainLayout, 600, 500); // Set initial window size
        primaryStage.setScene(scene);
        primaryStage.show();

        // Ensure resources are closed when the application is closed
        primaryStage.setOnCloseRequest(event -> {
            disconnect();
        });
    }

    /**
     * Attempts to connect to the chat server.
     */
    private void connectToServer() {
        userName = nameField.getText().trim();
        if (userName.isEmpty()) {
            showAlert("Error", "Please enter your name to connect.");
            return;
        }

        try {
            socket = new Socket(SERVER_IP, SERVER_PORT);
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            writer = new PrintWriter(socket.getOutputStream(), true); // true for auto-flush

            // Send the username to the server immediately after connecting
            writer.println(userName);

            // Enable message input and send button, disable name and connect fields
            messageField.setDisable(false);
            sendButton.setDisable(false);
            nameField.setDisable(true);
            connectButton.setDisable(true);

            chatArea.appendText("Connected to the chat server as " + userName + ".\n");

            // Start a new thread to listen for incoming messages from the server
            new Thread(this::listenForMessages).start();

        } catch (UnknownHostException e) {
            showAlert("Connection Error", "Server not found: " + SERVER_IP);
            chatArea.appendText("Error: Server not found.\n");
        } catch (IOException e) {
            showAlert("Connection Error", "Could not connect to server: " + e.getMessage());
            chatArea.appendText("Error: Could not connect to server.\n");
            disconnect(); // Attempt to clean up if connection fails
        }
    }

    /**
     * Sends a message from the client to the server.
     */
    private void sendMessage() {
        String message = messageField.getText().trim();
        if (!message.isEmpty()) {
            writer.println(message); // Send the message to the server
            chatArea.appendText("You: " + message + "\n"); // Display own message in chat area
            messageField.clear(); // Clear the input field
        }
    }

    /**
     * Listens for incoming messages from the server in a separate thread.
     */
    private void listenForMessages() {
        try {
            String message;
            while ((message = reader.readLine()) != null) {
                final String receivedMessage = message;
                // Update the UI on the JavaFX Application Thread
                Platform.runLater(() -> chatArea.appendText(receivedMessage + "\n"));
            }
        } catch (IOException e) {
            // Server disconnected or error reading from server
            Platform.runLater(() -> {
                chatArea.appendText("Disconnected from server.\n");
                showAlert("Connection Lost", "You have been disconnected from the server.");
                disconnect(); // Clean up resources
            });
        }
    }

    /**
     * Disconnects from the server and cleans up resources.
     */
    private void disconnect() {
        try {
            if (reader != null) reader.close();
            if (writer != null) writer.close();
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            System.err.println("Error closing client resources: " + e.getMessage());
        } finally {
            // Reset UI elements
            Platform.runLater(() -> {
                messageField.setDisable(true);
                sendButton.setDisable(true);
                nameField.setDisable(false);
                connectButton.setDisable(false);
                nameField.clear();
                messageField.clear();
            });
        }
    }

    /**
     * Shows an alert dialog.
     * @param title The title of the alert.
     * @param message The message content of the alert.
     */
    private void showAlert(String title, String message) {
        Platform.runLater(() -> { // Ensure alert is shown on UI thread
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }

    @Override
    public void stop() {
        disconnect(); // Ensure disconnection when the application is closed
        System.out.println("Chat client stopped.");
    }
}
