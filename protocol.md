# Smart Farming Protocol

This document describes the application-layer communication protocol used in the Smart Farming solution.

## 1. Terminology
*   **Sensor Node**: A device with attached sensors (reporting data) and actuators (receiving commands).
*   **Control Panel Node**: A client used by farmers to visualize data and send control commands.
*   **Server**: The central hub that routes messages between nodes.
*   **Actuator**: A component on a sensor node that can be controlled (e.g., Fan, Heater).
*   **Sensor**: A component that measures environmental data (e.g., Temperature, Humidity).

## 2. Transport Layer
*   **Protocol**: TCP (Transmission Control Protocol)
*   **Port**: 8888
*   **Justification**: TCP ensures reliable delivery of control commands and sensor data, which is critical for maintaining the greenhouse environment. Connection-oriented communication simplifies the server's management of active nodes.

## 3. Architecture
*   **Client-Server Model**:
    *   All Sensor Nodes and Control Panel Nodes act as **Clients**.
    *   A central **Server** accepts connections, maintains a registry of active nodes, and routes messages.
*   **Justification**: A centralized server simplifies the discovery of nodes. Sensor nodes do not need to know about Control Panels directly; they simply push data to the central hub.

*   **Flow**:
    *   Sensor Nodes -> Server -> Control Panel Nodes (Data push)
    *   Control Panel Nodes -> Server -> Sensor Nodes (Command push)

## 4. Protocol Characteristics
*   **Connection-Oriented**: Uses TCP sockets.
*   **Stateful**: The Server maintains a state (Registry) of all currently connected and logged-in nodes. Messages are routed based on this active session state.

## 5. Message Format
Messages are text-based strings ending with a newline `\n`.
Format: `TYPE;KEY1=VAL1|KEY2=VAL2...`

*   **Separator**: `;` separates the Message Type from the Payload.
*   **Payload**: Key-Value pairs separated by `|`.
*   **Key-Value**: Separated by `=`.
*   **Justification**: A text-based format with simple separators is human-readable, easy to debug using standard network tools, and lightweight to parse compared to complex formats like XML or JSON.

### 5.1 Message Types
| Type | Sender | Receiver | Description |
| :--- | :--- | :--- | :--- |
| `LOGIN` | Client | Server | Identifies the client upon connection. |
| `LOGIN_ACK` | Server | Client | Acknowledges successful login. |
| `DATA` | Sensor Node | Control Panel | Contains sensor readings. |
| `STATUS` | Sensor Node | Control Panel | Contains actuator status (ON/OFF). |
| `CMD` | Control Panel | Sensor Node | Command to control an actuator. |
| `CMD_ACK` | Sensor Node | Control Panel | Acknowledges command execution. |
| `LIST` | Control Panel | Server | Request for a list of connected nodes. |
| `NODE_LIST` | Server | Control Panel | Response containing connected nodes. |
| `ERROR` | Any | Any | Reports an error. |

## 5. Detailed Message Payloads

### 5.1 Login
*   **Format**: `LOGIN;ID=<NodeID>|TYPE=<SENSOR/CONTROL>|GREENHOUSE_ID=<GHID>`
*   **Example**: `LOGIN;ID=node1|TYPE=SENSOR|GREENHOUSE_ID=greenhouse1`

### 5.2 Sensor Data
*   **Format**: `DATA;NODE_ID=<NodeID>|GREENHOUSE_ID=<GHID>|<SENSOR_TYPE_INDEX>=<VALUE>...`
*   **Note**: Sensor keys are formatted as `TYPE_INDEX` (e.g., `TEMP_0`, `HUM_1`) to support multiple sensors of the same type.
*   **Example**: `DATA;NODE_ID=node1|GREENHOUSE_ID=gh1|TEMP_0=24.5|HUM_0=60`

### 5.3 Actuator Status
*   **Format**: `STATUS;NODE_ID=<NodeID>|GREENHOUSE_ID=<GHID>|<ACTUATOR_TYPE_INDEX>=<STATUS>...`
*   **Example**: `STATUS;NODE_ID=node1|GREENHOUSE_ID=gh1|FAN_0=ON|WINDOW_0=CLOSED`

### 5.4 Command
*   **Format**: `CMD;TARGET=<NodeID>|ACTUATOR=<ACTUATOR_ID>|VALUE=<NEW_VALUE>`
*   **Example**: `CMD;TARGET=node1|ACTUATOR=FAN_0|VALUE=OFF`

### 5.5 Command Acknowledgement
*   **Format**: `CMD_ACK;NODE_ID=<NodeID>|ACTUATOR=<ACTUATOR_ID>|STATUS=<NEW_STATUS>`
*   **Example**: `CMD_ACK;NODE_ID=node1|ACTUATOR=FAN_0|STATUS=OFF`

## 6. Error Handling
*   If a target node is not found, the Server responds with an `ERROR` message.
*   **Format**: `ERROR;MSG=<Description>`

## 7. Security
*   Nodes are identified by their ID. In this simulation, no advanced authentication (passwords/tokens) is implemented.
*   The server validates that `CMD` messages are routed to the correct destination.

## 8. Scenario Walkthrough
**Scenario**: A farmer notices the temperature in Greenhouse 1 is too high and decides to turn on the fan.

1.  **Initialization**:
    *   `sensor1` connects to Server. Sends: `LOGIN;ID=sensor1|TYPE=SENSOR|GREENHOUSE_ID=GH1`
    *   Server responds: `LOGIN_ACK;STATUS=OK`
    *   `cp1` (Control Panel) connects. Sends: `LOGIN;ID=cp1|TYPE=CONTROL`
    *   Server responds: `LOGIN_ACK;STATUS=OK`

2.  **Data Reporting**:
    *   `sensor1` measures 30°C. It pushes data to Server:
        `DATA;NODE_ID=sensor1|GREENHOUSE_ID=GH1|TEMP_0=30.0`
    *   Server broadcasts this message to `cp1`.
    *   `cp1` displays: `Temperature (TEMP_0): 30.0 °C`

3.  **Command Execution**:
    *   Farmer selects "Turn On Fan". `cp1` sends command:
        `CMD;TARGET=sensor1|ACTUATOR=FAN_0|VALUE=ON`
    *   Server forwards this message to `sensor1`.
    *   `sensor1` receives command, sets Fan object to ON.
    *   `sensor1` sends acknowledgement:
        `CMD_ACK;NODE_ID=sensor1|ACTUATOR=FAN_0|STATUS=ON`
    *   Server forwards ACK to `cp1`.
    *   `cp1` updates UI to show Fan is ON.

## 9. Reliability Mechanisms
*   **Connection Recovery**: Clients (Sensor Nodes and Control Panels) implement automatic reconnection logic. If the TCP connection to the server is lost (e.g., server restart or network failure), the client enters a loop attempting to reconnect every 5 seconds until successful.
*   **Acknowledgement**: Critical actions (like Login and Commands) require an explicit Acknowledgement (`LOGIN_ACK`, `CMD_ACK`) from the receiver. If an ACK is not received (implicit in this design, though code focuses on happy path), the user is notified via the UI or logs.
*   **Justification**: In a real-world greenhouse, network connectivity might be intermittent (e.g., rural WiFi). Automatic reconnection ensures the system recovers without manual intervention, preventing data loss or loss of control for extended periods.
