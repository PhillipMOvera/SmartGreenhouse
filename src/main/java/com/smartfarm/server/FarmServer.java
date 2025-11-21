package com.smartfarm.server;

import com.smartfarm.utils.SmartFarmSocket;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * The main server class for the Smart Farm system.
 * <p>
 * It listens for incoming TCP connections from Sensor Nodes and Control Panel Nodes,
 * and spawns a {@link ClientHandler} thread for each connection.
 * </p>
 */
public class FarmServer {
    private static final int PORT = 8888;

    /**
     * The entry point of the server application.
     * <p>
     * Starts the server on port 8888 and continuously accepts client connections.
     * Each successful connection is handed off to a separate thread.
     * </p>
     *
     * @param args Command line arguments (not used).
     */
    public static void main(String[] args) {
        NodeRegistry registry = new NodeRegistry();

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Smart Farm Server started on port " + PORT);

            while (true) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    SmartFarmSocket smartSocket = new SmartFarmSocket(clientSocket);
                    ClientHandler handler = new ClientHandler(smartSocket, registry);
                    new Thread(handler).start();
                } catch (IOException e) {
                    System.err.println("Error accepting connection: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.err.println("Could not start server: " + e.getMessage());
        }
    }
}
