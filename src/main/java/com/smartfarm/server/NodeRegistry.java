package com.smartfarm.server;

import com.smartfarm.protocol.Message;
import com.smartfarm.protocol.MessageType;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Manages connected nodes and handles message routing within the Smart Farm server.
 * <p>
 * Maintains a thread-safe registry of all active {@link ClientHandler} instances, keyed by their Node ID.
 * Provides methods to register/unregister nodes and broadcast messages to specific groups.
 * </p>
 */
public class NodeRegistry {
    private final Map<String, ClientHandler> nodes = new ConcurrentHashMap<>();

    /**
     * Registers a new node in the system.
     * <p>
     * Adds the node to the internal map and triggers a broadcast of the updated node list
     * to all connected Control Panels.
     * </p>
     *
     * @param nodeId  The unique identifier of the node.
     * @param handler The ClientHandler responsible for this node.
     */
    public void registerNode(String nodeId, ClientHandler handler) {
        nodes.put(nodeId, handler);
        System.out.println("Registered node: " + nodeId + " (" + handler.getNodeType() + ")");
        broadcastNodeList();
    }

    /**
     * Removes a node from the system.
     * <p>
     * Removes the node from the internal map and triggers a broadcast of the updated node list
     * to all connected Control Panels.
     * </p>
     *
     * @param nodeId The unique identifier of the node to remove.
     */
    public void unregisterNode(String nodeId) {
        if (nodeId != null) {
            nodes.remove(nodeId);
            System.out.println("Unregistered node: " + nodeId);
            broadcastNodeList();
        }
    }

    /**
     * Retrieves the handler for a specific node.
     *
     * @param nodeId The ID of the node to retrieve.
     * @return The ClientHandler for the node, or null if not found.
     */
    public ClientHandler getNode(String nodeId) {
        return nodes.get(nodeId);
    }

    /**
     * Broadcasts a message to ALL connected nodes.
     *
     * @param message The message to send.
     */
    public void broadcast(Message message) {
        for (ClientHandler handler : nodes.values()) {
            try {
                handler.sendMessage(message);
            } catch (Exception e) {
                System.err.println("Failed to send broadcast to " + handler.getNodeId());
            }
        }
    }
    
    /**
     * Broadcasts a message only to nodes of type "CONTROL".
     *
     * @param message The message to send.
     */
    public void broadcastToControlPanels(Message message) {
         for (ClientHandler handler : nodes.values()) {
            if ("CONTROL".equalsIgnoreCase(handler.getNodeType())) {
                try {
                    handler.sendMessage(message);
                } catch (Exception e) {
                    System.err.println("Failed to send to control panel " + handler.getNodeId());
                }
            }
        }
    }

    /**
     * Generates a comma-separated string representation of all connected nodes.
     * <p>
     * Format: ID:TYPE:GREENHOUSE_ID
     * </p>
     *
     * @return The formatted node list string.
     */
    public String getNodeListString() {
        return nodes.values().stream()
                .map(h -> h.getNodeId() + ":" + h.getNodeType() + ":" + (h.getGreenhouseId() == null ? "N/A" : h.getGreenhouseId()))
                .collect(Collectors.joining(","));
    }

    private void broadcastNodeList() {
        Message msg = new Message(MessageType.NODE_LIST);
        String listStr = getNodeListString();
        System.out.println("[DEBUG] Broadcasting Node List: " + listStr);
        msg.put("NODES", listStr);
        
        broadcastToControlPanels(msg);
    }
}
