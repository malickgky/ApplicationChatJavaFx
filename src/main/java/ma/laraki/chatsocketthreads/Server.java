package ma.laraki.chatsocketthreads;

// Server.java
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * A simple multi-threaded chat server that accepts client connections,
 * receives messages, and broadcasts them to all connected clients.
 */
public class Server {

    private static final int PORT = 12345; // Port number for the server
    private static List<ClientHandler> clients = Collections.synchronizedList(new ArrayList<>()); // List to hold all connected clients
    private static ExecutorService pool = Executors.newFixedThreadPool(10); // Thread pool to manage client connections

    public static void main(String[] args) {
        System.out.println("Chat Server Started on port " + PORT);
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            // Continuously listen for new client connections
            while (true) {
                Socket clientSocket = serverSocket.accept(); // Accept a new client connection
                System.out.println("New client connected: " + clientSocket.getInetAddress().getHostAddress());
                ClientHandler clientHandler = new ClientHandler(clientSocket); // Create a new handler for the client
                clients.add(clientHandler); // Add the client handler to the list
                pool.execute(clientHandler); // Execute the client handler in a new thread from the pool
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        } finally {
            pool.shutdown(); // Shut down the thread pool when the server stops
        }
    }

    /**
     * Broadcasts a message from one client to all other connected clients.
     *
     * @param senderHandler The ClientHandler of the client who sent the message.
     * @param message The message to broadcast.
     */
    public static void broadcastMessage(ClientHandler senderHandler, String message) {
        synchronized (clients) { // Synchronize access to the clients list to prevent concurrent modification issues
            for (ClientHandler client : clients) {
                if (client != senderHandler) { // Don't send the message back to the sender
                    client.sendMessage(message); // Send the message to each client
                }
            }
        }
    }

    /**
     * Handles individual client connections. Each client connection runs in its own thread.
     */
    private static class ClientHandler implements Runnable {
        private Socket clientSocket;
        private BufferedReader reader;
        private PrintWriter writer;
        private String clientName; // Name of the client

        public ClientHandler(Socket socket) {
            this.clientSocket = socket;
            try {
                // Initialize input and output streams for communication with the client
                this.reader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                this.writer = new PrintWriter(clientSocket.getOutputStream(), true); // true for auto-flush
            } catch (IOException e) {
                System.err.println("Error setting up client streams: " + e.getMessage());
            }
        }

        @Override
        public void run() {
            try {
                // First message from client is expected to be their name
                clientName = reader.readLine();
                if (clientName == null) { // If client disconnects immediately
                    throw new IOException("Client disconnected before sending name.");
                }
                System.out.println(clientName + " has joined the chat.");
                broadcastMessage(this, clientName + " has joined the chat.");

                String message;
                // Continuously read messages from the client
                while ((message = reader.readLine()) != null) {
                    System.out.println(clientName + ": " + message);
                    // Broadcast the received message to all other clients
                    broadcastMessage(this, clientName + ": " + message);
                }
            } catch (IOException e) {
                // Handle client disconnection or other read errors
                if (clientName != null) {
                    System.out.println(clientName + " has left the chat.");
                    broadcastMessage(this, clientName + " has left the chat.");
                } else {
                    System.out.println("A client disconnected unexpectedly.");
                }
            } finally {
                // Clean up resources when the client disconnects
                try {
                    if (reader != null) reader.close();
                    if (writer != null) writer.close();
                    if (clientSocket != null) clientSocket.close();
                } catch (IOException e) {
                    System.err.println("Error closing client resources: " + e.getMessage());
                }
                clients.remove(this); // Remove the client handler from the list
            }
        }

        /**
         * Sends a message to this specific client.
         *
         * @param message The message to send.
         */
        public void sendMessage(String message) {
            writer.println(message);
        }
    }
}
