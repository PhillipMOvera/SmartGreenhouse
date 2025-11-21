package com.smartfarm.server;

import com.smartfarm.protocol.Message;
import com.smartfarm.protocol.MessageType;
import com.smartfarm.utils.SmartFarmSocket;

import java.io.IOException;

/**
 * Handles communication with a single connected client (Sensor Node or Control Panel).
 * <p>
 * Responsible for:
 * 1. Performing the initial handshake (LOGIN).
 * 2. Listening for incoming messages.
 * 3. Routing messages to other nodes or to the registry via {@link NodeRegistry}.
 * </p>
 */
public class ClientHandler implements Runnable {
    private String nodeId;
    private String nodeType; 
    private String greenhouseId;
    private final SmartFarmSocket socket;
    private final NodeRegistry registry;

    /**
     * Creates a new ClientHandler.
     *
     * @param socket   The socket wrapper for the client connection.
     * @param registry The server's node registry.
     */
    public ClientHandler(SmartFarmSocket socket, NodeRegistry registry) {
        this.socket = socket;
        this.registry = registry;
    }

    public String getNodeId() {
        return nodeId;
    }
    
    public String getNodeType() {
        return nodeType;
    }

    public String getGreenhouseId() {
        return greenhouseId;
    }

    /**
     * Sends a message to this client.
     *
     * @param message The message to send.
     */
    public void sendMessage(Message message) {
        socket.send(message);
    }

    /**
     * Main execution loop for handling the client connection.
     * <p>
     * 1. Waits for a LOGIN message.
     * 2. Registers the node with the {@link NodeRegistry}.
     * 3. Enters a loop to receive and process messages until the connection closes.
     * 4. Unregisters the node upon disconnection.
     * </p>
     */
    @Override
    public void run() {
        try {
            Message loginMsg = socket.receive();
            if (loginMsg == null || loginMsg.getType() != MessageType.LOGIN) {
                System.err.println("Invalid handshake from client");
                return;
            }

            this.nodeId = loginMsg.get("ID");
            this.nodeType = loginMsg.get("TYPE");
            this.greenhouseId = loginMsg.get("GREENHOUSE_ID");

            if (nodeId == null || nodeType == null) {
                System.err.println("Missing ID or TYPE in login");
                return;
            }

            Message ack = new Message(MessageType.LOGIN_ACK);
            ack.put("STATUS", "OK");
            socket.send(ack);

            registry.registerNode(nodeId, this);

            while (!socket.isClosed()) {
                Message msg = socket.receive();
                if (msg == null) break; 

                processMessage(msg);
            }

        } catch (IOException e) {
            System.err.println("Connection error with node " + nodeId + ": " + e.getMessage());
        } finally {
            registry.unregisterNode(nodeId);
            try {
                socket.close();
            } catch (IOException e) {
            }
        }
    }

    /**
     * Processes an incoming message based on its type.
     * <p>
     * - DATA/STATUS: Broadcasts to all Control Panels.
     * - CMD: Routes to the specified target node.
     * - CMD_ACK: Broadcasts to all Control Panels (to update UI).
     * - LIST: Sends the current node list back to the requester.
     * </p>
     *
     * @param msg The received message.
     */
    private void processMessage(Message msg) {
        switch (msg.getType()) {
            case DATA:
                registry.broadcastToControlPanels(msg);
                break;
            case STATUS:
                registry.broadcastToControlPanels(msg);
                break;
            case CMD:
                String targetId = msg.get("TARGET");
                if (targetId != null) {
                    ClientHandler target = registry.getNode(targetId);
                    if (target != null) {
                        msg.put("SENDER", this.nodeId);
                        target.sendMessage(msg);
                    } else {
                        Message error = new Message(MessageType.ERROR);
                        error.put("MSG", "Target node not found: " + targetId);
                        sendMessage(error);
                    }
                }
                break;
            case CMD_ACK:
                msg.put("NODE_ID", this.nodeId);
                registry.broadcastToControlPanels(msg);
                break;
            case LIST:
                Message listMsg = new Message(MessageType.NODE_LIST);
                listMsg.put("NODES", registry.getNodeListString());
                sendMessage(listMsg);
                break;
            default:
                System.out.println("Received unknown message type: " + msg.getType());
        }
    }
}
