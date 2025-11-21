package com.smartfarm.sensor;

import com.smartfarm.protocol.Message;
import com.smartfarm.protocol.MessageType;
import com.smartfarm.utils.SmartFarmSocket;

import java.io.IOException;
import java.net.Socket;

/**
 * Represents a physical Sensor Node in the Smart Farm system.
 * <p>
 * A Sensor Node is responsible for:
 * 1. Connecting to the FarmServer.
 * 2. Periodically reporting data from all attached sensors.
 * 3. Reporting the status of all attached actuators.
 * 4. Listening for and executing control commands to change actuator states.
 * 5. Automatically reconnecting if the connection is lost.
 * </p>
 */
public class SensorNode {
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 8888;
    
    private final String nodeId;
    private final String greenhouseId;
    private final java.util.List<Sensor> sensors = new java.util.ArrayList<>();
    private final java.util.List<Actuator> actuators = new java.util.ArrayList<>();
    private SmartFarmSocket socket;
    private volatile boolean running = true;

    /**
     * Initializes a new Sensor Node with the specified configuration.
     * <p>
     * Parses the comma-separated lists of sensor and actuator types and creates
     * the corresponding concrete instances. Assigns unique IDs (e.g., TEMP_0, FAN_1)
     * to handle multiple devices of the same type.
     * </p>
     *
     * @param nodeId        The unique identifier for this node.
     * @param greenhouseId  The identifier of the greenhouse this node belongs to.
     * @param sensorTypes   Comma-separated list of sensor types (e.g., "TEMP,HUM").
     * @param actuatorTypes Comma-separated list of actuator types (e.g., "FAN,HEATER").
     */
    public SensorNode(String nodeId, String greenhouseId, String sensorTypes, String actuatorTypes) {
        this.nodeId = nodeId;
        this.greenhouseId = greenhouseId;
        
        if (sensorTypes != null && !sensorTypes.isEmpty()) {
            java.util.Map<String, Integer> typeCounts = new java.util.HashMap<>();
            for (String type : sensorTypes.split(",")) {
                Sensor s = null;
                String uType = type.toUpperCase();
                switch (uType) {
                    case "TEMP": s = new ConcreteSensors.TemperatureSensor(); break;
                    case "HUM": s = new ConcreteSensors.HumiditySensor(); break;
                    case "SOIL": s = new ConcreteSensors.SoilMoistureSensor(); break;
                    case "LIGHT": s = new ConcreteSensors.LightSensor(); break;
                    case "CO2": s = new ConcreteSensors.CO2Sensor(); break;
                    default: System.err.println("Unknown sensor type: " + type);
                }
                if (s != null) {
                    int count = typeCounts.getOrDefault(uType, 0);
                    s.setId(uType + "_" + count);
                    typeCounts.put(uType, count + 1);
                    sensors.add(s);
                }
            }
        }

        if (actuatorTypes != null && !actuatorTypes.isEmpty()) {
            java.util.Map<String, Integer> typeCounts = new java.util.HashMap<>();
            for (String type : actuatorTypes.split(",")) {
                Actuator a = null;
                String uType = type.toUpperCase();
                switch (uType) {
                    case "HEATER": a = new ConcreteActuators.HeaterActuator(); break;
                    case "FAN": a = new ConcreteActuators.FanActuator(); break;
                    case "WINDOW": a = new ConcreteActuators.WindowActuator(); break;
                    case "SPRINKLER": a = new ConcreteActuators.SprinklerActuator(); break;
                    case "LIGHT": a = new ConcreteActuators.LightActuator(); break;
                    default: System.err.println("Unknown actuator type: " + type);
                }
                if (a != null) {
                    int count = typeCounts.getOrDefault(a.getType(), 0); 
                    a.setId(a.getType() + "_" + count);
                    typeCounts.put(a.getType(), count + 1);
                    actuators.add(a);
                }
            }
        }
    }

    /**
     * Starts the main execution loop of the Sensor Node.
     * <p>
     * 1. Establishes a TCP connection to the server.
     * 2. Performs the login handshake.
     * 3. Spawns a separate thread to listen for incoming commands.
     * 4. Enters a loop to read sensors and report data/status every 5 seconds.
     * 5. Handles connection failures by attempting to reconnect after a delay.
     * </p>
     */
    public void start() {
        while (running) {
            try {
                System.out.println("Connecting to server...");
                Socket rawSocket = new Socket(SERVER_HOST, SERVER_PORT);
                this.socket = new SmartFarmSocket(rawSocket);
                
                Message login = new Message(MessageType.LOGIN);
                login.put("ID", nodeId);
                login.put("TYPE", "SENSOR");
                login.put("GREENHOUSE_ID", greenhouseId);
                socket.send(login);
                
                Message ack = socket.receive();
                if (ack == null || ack.getType() != MessageType.LOGIN_ACK) {
                    System.err.println("Login failed. Retrying in 5s...");
                    Thread.sleep(5000);
                    continue;
                }
                System.out.println("Sensor Node " + nodeId + " (Greenhouse " + greenhouseId + ") connected.");

                Thread cmdThread = new Thread(this::listenForCommands);
                cmdThread.start();

                while (running && !socket.isClosed()) {
                    for (Sensor s : sensors) {
                        s.update();
                    }
                    
                    if (!sensors.isEmpty()) {
                        Message data = new Message(MessageType.DATA);
                        data.put("NODE_ID", nodeId);
                        data.put("GREENHOUSE_ID", greenhouseId);
                        for (Sensor s : sensors) {
                            data.put(s.getId(), String.valueOf(s.getValue()));
                        }
                        socket.send(data);
                    }
                    
                    if (!actuators.isEmpty()) {
                        Message status = new Message(MessageType.STATUS);
                        status.put("NODE_ID", nodeId);
                        status.put("GREENHOUSE_ID", greenhouseId);
                        for (Actuator a : actuators) {
                            status.put(a.getId(), a.getStatus());
                        }
                        socket.send(status);
                    }
                    
                    try {
                        Thread.sleep(5000); 
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }

            } catch (IOException e) {
                System.err.println("Connection lost: " + e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
            
            if (running) {
                System.out.println("Reconnecting in 5 seconds...");
                try {
                    Thread.sleep(5000);
                } catch (InterruptedException e) {
                    break;
                }
            }
        }
    }

    /**
     * Listens for incoming commands from the server (originating from Control Panels).
     * <p>
     * When a CMD message is received, it updates the target actuator's state and sends back
     * a CMD_ACK message to confirm execution.
     * </p>
     */
    private void listenForCommands() {
        try {
            while (running && !socket.isClosed()) {
                Message msg = socket.receive();
                if (msg == null) break;

                if (msg.getType() == MessageType.CMD) {
                    String targetActuator = msg.get("ACTUATOR");
                    String value = msg.get("VALUE");
                    
                    if (targetActuator != null && value != null) {
                        boolean found = false;
                        for (Actuator a : actuators) {
                            if (a.getId().equals(targetActuator)) {
                                a.setStatus(value);
                                found = true;
                                
                                Message ack = new Message(MessageType.CMD_ACK);
                                ack.put("ACTUATOR", targetActuator);
                                ack.put("STATUS", value);
                                ack.put("NODE_ID", nodeId);
                                ack.put("GREENHOUSE_ID", greenhouseId);
                                socket.send(ack);
                                break;
                            }
                        }
                        if (!found) {
                            System.out.println("Received command for unknown actuator: " + targetActuator);
                        }
                    }
                }
            }
        } catch (IOException e) {
            if (running) {
                System.err.println("Error reading commands: " + e.getMessage());
            }
        }
    }


    public static void main(String[] args) {
        if (args.length < 4) {
            System.out.println("Usage: java com.smartfarm.sensor.SensorNode <NODE_ID> <GREENHOUSE_ID> <SENSORS> <ACTUATORS>");
            System.out.println("Example: java ... sensor1 GH1 TEMP,HUM HEATER,FAN");
            return;
        }
        new SensorNode(args[0], args[1], args[2], args[3]).start();
    }
}
