package com.smartfarm.protocol;

/**
 * Defines the different types of messages in the Smart Farming Protocol.
 */
public enum MessageType {
    LOGIN,          // Client identification
    LOGIN_ACK,      // Server acknowledgement of login
    DATA,           // Sensor data report
    CMD,            // Control command
    CMD_ACK,        // Command execution acknowledgement
    LIST,           // Request for list of nodes
    NODE_LIST,      // Response with list of nodes
    STATUS,         // Actuator status report
    ERROR           // Error reporting
}
