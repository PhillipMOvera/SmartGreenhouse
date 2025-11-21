package com.smartfarm.control;

import com.smartfarm.protocol.Message;
import com.smartfarm.protocol.MessageType;
import com.smartfarm.utils.SmartFarmSocket;

import java.io.IOException;
import java.net.Socket;
import java.util.Scanner;

/**
 * Represents a Control Panel client in the Smart Farm system.
 * <p>
 * A Control Panel provides a Command Line Interface (CLI) for users to:
 * 1. View a list of active Greenhouses.
 * 2. Select a specific Greenhouse and its sensors.
 * 3. View real-time sensor data.
 * 4. View and toggle the status of actuators (e.g., turn fans on/off).
 * </p>
 */
public class ControlPanel {
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 8888;
    
    private final String nodeId;
    private SmartFarmSocket socket;
    private volatile boolean running = true;
    private String selectedGreenhouseId = null;
    private final java.util.Set<String> availableGreenhouses = new java.util.HashSet<>();
    private volatile boolean viewingSensorData = false;
    
    private static class NodeInfo {
        String id;
        String greenhouseId;
        java.util.Map<String, String> sensorData = new java.util.HashMap<>();
        java.util.Map<String, String> actuatorStatus = new java.util.HashMap<>();
        
        NodeInfo(String id, String greenhouseId) {
            this.id = id;
            this.greenhouseId = greenhouseId;
        }
    }

    private final java.util.List<NodeInfo> knownNodes = new java.util.ArrayList<>();

    /**
     * Creates a new Control Panel instance.
     *
     * @param nodeId The unique identifier for this Control Panel.
     */
    public ControlPanel(String nodeId) {
        this.nodeId = nodeId;
    }

    /**
     * Starts the Control Panel application.
     * <p>
     * 1. Connects to the server.
     * 2. Performs login.
     * 3. Starts a background thread to listen for server messages.
     * 4. Requests the initial list of nodes.
     * 5. Enters the main user input loop (Menu).
     * </p>
     */
    public void start() {
        try {
            Socket rawSocket = new Socket(SERVER_HOST, SERVER_PORT);
            this.socket = new SmartFarmSocket(rawSocket);
            
            Message login = new Message(MessageType.LOGIN);
            login.put("ID", nodeId);
            login.put("TYPE", "CONTROL");
            socket.send(login);
            
            Message ack = socket.receive();
            if (ack == null || ack.getType() != MessageType.LOGIN_ACK) {
                System.err.println("Login failed");
                return;
            }
            System.out.println("Control Panel " + nodeId + " connected.");

            new Thread(this::listenForMessages).start();
            
            socket.send(new Message(MessageType.LIST));

            Scanner scanner = new Scanner(System.in);
            while (running) {
                printMenu();
                String input = scanner.nextLine();
                handleInput(input, scanner);
            }

        } catch (IOException e) {
            System.err.println("Connection error: " + e.getMessage());
        }
    }

    /**
     * Listens for incoming messages from the server.
     * <p>
     * Handles:
     * - STATUS/DATA: Updates local cache of node state and refreshes view if active.
     * - CMD_ACK: Confirms command execution.
     * - NODE_LIST: Updates the list of available greenhouses and nodes.
     * - ERROR: Displays error messages.
     * </p>
     */
    private void listenForMessages() {
        try {
            while (running && !socket.isClosed()) {
                Message msg = socket.receive();
                if (msg == null) break;

                switch (msg.getType()) {
                    case STATUS:
                         String sNodeId = msg.get("NODE_ID");
                         for (NodeInfo node : knownNodes) {
                             if (node.id.equals(sNodeId)) {
                                 for (java.util.Map.Entry<String, String> entry : msg.getPayload().entrySet()) {
                                     if (!entry.getKey().equals("NODE_ID") && !entry.getKey().equals("GREENHOUSE_ID")) {
                                         node.actuatorStatus.put(entry.getKey(), entry.getValue());
                                     }
                                 }
                                 break;
                             }
                         }
                         break;
                    case DATA:
                        String nodeId = msg.get("NODE_ID");
                        
                        for (NodeInfo node : knownNodes) {
                            if (node.id.equals(nodeId)) {
                                for (java.util.Map.Entry<String, String> entry : msg.getPayload().entrySet()) {
                                    if (!entry.getKey().equals("NODE_ID") && !entry.getKey().equals("GREENHOUSE_ID")) {
                                        node.sensorData.put(entry.getKey(), entry.getValue());
                                    }
                                }
                                break;
                            }
                        }
                        
                        if (viewingSensorData && selectedGreenhouseId != null) {
                            refreshSensorView();
                        }
                        break;
                    case CMD_ACK:
                        System.out.println("\n[ACK] Node " + msg.get("NODE_ID") + 
                                " Actuator " + msg.get("ACTUATOR") + " is " + msg.get("STATUS"));
                        break;
                    case NODE_LIST:
                        String nodesStr = msg.get("NODES");
                        updateGreenhouseList(nodesStr);
                        break;
                    case ERROR:
                        System.err.println("\n[ERROR] " + msg.get("MSG"));
                        break;
                    default:
                }
            }
        } catch (IOException e) {
            if (running) {
                System.err.println("Error reading messages: " + e.getMessage());
            }
        }
    }


    private void updateGreenhouseList(String nodesStr) {
        if (nodesStr == null || nodesStr.isEmpty()) return;
        
        availableGreenhouses.clear();
        knownNodes.clear();
        
        String[] nodes = nodesStr.split(",");
        for (String node : nodes) {
            String[] parts = node.split(":");
            if (parts.length >= 3) {
                String id = parts[0];
                String type = parts[1];
                String ghId = parts[2];
                
                if ("SENSOR".equalsIgnoreCase(type)) {
                    knownNodes.add(new NodeInfo(id, ghId));
                    
                    if (!"N/A".equals(ghId) && ghId != null && !ghId.isEmpty()) {
                        availableGreenhouses.add(ghId);
                    }
                }
            }
        }
    }

    private void printMenu() {
        System.out.println("\n--- Menu ---");
        if (selectedGreenhouseId == null) {
            System.out.println("Current Greenhouse: NONE");
            System.out.println("1. Select Greenhouse");
            System.out.println("2. Exit");
        } else {
            System.out.println("Current Greenhouse: " + selectedGreenhouseId);
            System.out.println("1. Change Greenhouse");
            System.out.println("2. View Sensor Data");
            System.out.println("3. View/Change Actuator Status");
            System.out.println("4. Exit");
        }
        System.out.print("> ");
    }

    private void handleInput(String input, Scanner scanner) {
        if (selectedGreenhouseId == null) {
            switch (input) {
                case "1":
                    selectGreenhouse(scanner);
                    break;
                case "2":
                    exit();
                    break;
                default:
                    System.out.println("Invalid option");
            }
        } else {
            switch (input) {
                case "1":
                    selectGreenhouse(scanner);
                    break;
                case "2":
                    viewSensorData(scanner);
                    break;
                case "3":
                    sendCommand(scanner);
                    break;
                case "4":
                    exit();
                    break;
                default:
                    System.out.println("Invalid option");
            }
        }
    }
    
    private void refreshSensorView() {
        clearScreen();
        System.out.println("Sensor Readings for Greenhouse " + selectedGreenhouseId + ":");
        System.out.println("----------------------------------------");
        
        boolean found = false;
        for (NodeInfo node : knownNodes) {
            if (node.greenhouseId.equals(selectedGreenhouseId)) {
                found = true;
                // Dynamically print all sensors reported by this node
                // We want to group them or at least print nicely
                java.util.List<String> keys = new java.util.ArrayList<>(node.sensorData.keySet());
                java.util.Collections.sort(keys); // Sort to keep indices in order
                
                for (String key : keys) {
                     String val = node.sensorData.get(key);
                     String label = formatSensorLabel(key);
                     String unit = getUnitForSensor(key);
                     System.out.printf("%-25s %s %s%n", label + ":", val, unit);
                }
            }
        }
        if (!found) {
            System.out.println("No sensors found in this greenhouse.");
        }
        System.out.println("\n(Press ENTER to return to menu)");
    }

    private String formatSensorLabel(String key) {
        if (key.startsWith("TEMP")) return "Temperature (" + key + ")";
        if (key.startsWith("HUM")) return "Humidity (" + key + ")";
        if (key.startsWith("SOIL")) return "Soil Moisture (" + key + ")";
        if (key.startsWith("LIGHT")) return "Light (" + key + ")";
        if (key.startsWith("CO2")) return "CO2 (" + key + ")";
        return key;
    }

    private String getUnitForSensor(String key) {
        if (key.startsWith("TEMP")) return "°C";
        if (key.startsWith("HUM")) return "%";
        if (key.startsWith("SOIL")) return "%";
        if (key.startsWith("LIGHT")) return "lux";
        if (key.startsWith("CO2")) return "ppm";
        return "";
    }

    /**
     * Clears the terminal screen using ANSI escape codes.
     */
    private void clearScreen() {
        System.out.print("\033[H\033[2J");
        System.out.flush();
    }

    /**
     * Displays sensor data for the selected greenhouse.
     * <p>
     * Waits for user input (Enter key) to return to the main menu.
     * </p>
     *
     * @param scanner The scanner for reading user input.
     */
    private void viewSensorData(Scanner scanner) {
        if (selectedGreenhouseId == null) {
            System.out.println("No greenhouse selected.");
            return;
        }
        
        viewingSensorData = true;
        refreshSensorView();
        try {
            if (scanner.hasNextLine()) {
                scanner.nextLine();
            }
        } catch (Exception e) {}
        viewingSensorData = false;
    }
    
    /**
     * Interactive menu for viewing and toggling actuator status.
     * <p>
     * 1. Lists all nodes in the selected greenhouse.
     * 2. Prompts user to select a node.
     * 3. Displays actuator statuses for the selected node.
     * 4. Allows user to toggle actuators by entering their index number.
     * </p>
     *
     * @param scanner The scanner for reading user input.
     */
    private void sendCommand(Scanner scanner) {
        if (selectedGreenhouseId == null) {
            System.out.println("No greenhouse selected.");
            return;
        }

        java.util.List<NodeInfo> ghNodes = new java.util.ArrayList<>();
        for (NodeInfo node : knownNodes) {
            if (node.greenhouseId.equals(selectedGreenhouseId)) {
                ghNodes.add(node);
            }
        }

        if (ghNodes.isEmpty()) {
            System.out.println("No nodes in this greenhouse.");
            return;
        }

        System.out.println("Select Target Node:");
        for (int i = 0; i < ghNodes.size(); i++) {
            System.out.println((i + 1) + ". " + ghNodes.get(i).id);
        }
        System.out.print("Select Node (Number): ");
        
        int nodeIdx = -1;
        try {
            String input = scanner.nextLine();
            nodeIdx = Integer.parseInt(input) - 1;
        } catch (Exception e) {
            System.out.println("Invalid input.");
            return;
        }

        if (nodeIdx < 0 || nodeIdx >= ghNodes.size()) {
            System.out.println("Invalid selection.");
            return;
        }

        NodeInfo selectedNode = ghNodes.get(nodeIdx);

        while (true) {
             clearScreen();
             System.out.println("Actuator Status for " + selectedNode.id + ":");
             System.out.println("----------------------------------------");
             
             java.util.List<String> actuators = new java.util.ArrayList<>(selectedNode.actuatorStatus.keySet());
             java.util.Collections.sort(actuators);
             
             if (actuators.isEmpty()) {
                 System.out.println("(No actuators reported yet)");
             }

             int i = 1;
             for (String act : actuators) {
                 String status = selectedNode.actuatorStatus.getOrDefault(act, "UNKNOWN");
                 String label = formatActuatorLabel(act);
                 System.out.printf("%d. %-15s [%s]%n", i++, label, status);
             }
             System.out.println(i + ". Back");
             
             System.out.print("\nEnter actuator number to toggle (or " + i + " to go back): ");
             
             try {
                 String input = scanner.nextLine();
                 int actIdx = Integer.parseInt(input) - 1;
                 
                 if (actIdx == actuators.size()) {
                     return; // Back
                 }
                 
                 if (actIdx >= 0 && actIdx < actuators.size()) {
                     String targetActuator = actuators.get(actIdx);
                     String currentStatus = selectedNode.actuatorStatus.getOrDefault(targetActuator, "OFF");
                     String newValue = "OFF";
                     
                     if (targetActuator.startsWith("WINDOW")) {
                         newValue = "CLOSED".equalsIgnoreCase(currentStatus) ? "OPEN" : "CLOSED";
                     } else {
                         newValue = "ON".equalsIgnoreCase(currentStatus) ? "OFF" : "ON";
                     }
                     
                     Message cmd = new Message(MessageType.CMD);
                     cmd.put("TARGET", selectedNode.id);
                     cmd.put("ACTUATOR", targetActuator);
                     cmd.put("VALUE", newValue);
                     socket.send(cmd);
                     
                     System.out.println("Toggling " + formatActuatorLabel(targetActuator) + " to " + newValue + "...");
                     try { Thread.sleep(1000); } catch (InterruptedException e) {}
                 }
             } catch (Exception e) {
                 // Ignore invalid input
             }
        }
    }

    /**
     * Formats an actuator ID into a human-readable label.
     *
     * @param type The raw actuator ID (e.g., "FAN_0").
     * @return A formatted string (e.g., "Fan (FAN_0)").
     */
    private String formatActuatorLabel(String type) {
        if (type.startsWith("LIGHT_CONTROL")) return "Light (" + type + ")";
        if (type.startsWith("HEATER")) return "Heater (" + type + ")";
        if (type.startsWith("FAN")) return "Fan (" + type + ")";
        if (type.startsWith("WINDOW")) return "Window (" + type + ")";
        if (type.startsWith("SPRINKLER")) return "Sprinkler (" + type + ")";
        return type;
    }

    /**
     * Displays a list of available greenhouses and allows the user to select one.
     * <p>
     * Updates the selectedGreenhouseId upon valid selection.
     * Supports refreshing the list by sending a LIST request to the server.
     * </p>
     *
     * @param scanner The scanner for reading user input.
     */
    private void selectGreenhouse(Scanner scanner) {
        System.out.println("Available Greenhouses:");
        java.util.List<String> ghList = new java.util.ArrayList<>(availableGreenhouses);
        for (int i = 0; i < ghList.size(); i++) {
            System.out.println((i + 1) + ". " + ghList.get(i));
        }
        System.out.println("R. Refresh List");
        System.out.println("C. Cancel");
        
        System.out.print("Select Greenhouse (Number/R/C): ");
        String selection = scanner.nextLine().toUpperCase();
        
        if (selection.equals("R")) {
            socket.send(new Message(MessageType.LIST));
            System.out.println("Requesting list update...");
            return;
        }
        
        if (selection.equals("C")) {
            return;
        }

        try {
            int index = Integer.parseInt(selection) - 1;
            if (index >= 0 && index < ghList.size()) {
                selectedGreenhouseId = ghList.get(index);
                System.out.println("Selected Greenhouse: " + selectedGreenhouseId);
            } else {
                System.out.println("Invalid selection.");
            }
        } catch (NumberFormatException e) {
            System.out.println("Invalid input.");
        }
    }

    /**
     * Closes the connection and exits the application.
     */
    private void exit() {
        running = false;
        try {
            socket.close();
        } catch (IOException e) {
            // Ignore
        }
        System.exit(0);
    }

    /**
     * The entry point of the Control Panel application.
     *
     * @param args Command line arguments. Expected: <NODE_ID>
     */
    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Usage: java com.smartfarm.control.ControlPanel <NODE_ID>");
            return;
        }
        new ControlPanel(args[0]).start();
    }
}
