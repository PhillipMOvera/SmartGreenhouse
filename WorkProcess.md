# Work Process & Sprint Documentation

This document outlines the agile development process used to build the Smart Farming System. The project was divided into 3 logical sprints, each focusing on a specific layer of the distributed architecture.

---

## Sprint 1: Architecture & Connectivity
**Goal**: Establish the TCP communication foundation and define the protocol contract.


### Issues & Tasks
| Issue ID | Task Description | Type | Definition of Done | Status |
| :--- | :--- | :--- | :--- | :--- |
| **ARCH-1** | Define Communication Protocol | Design | `protocol.md` created with message formats defined. | Done |
| **SRV-1** | Implement TCP Server Skeleton | Backend | Server accepts connections on port 8888. | Done |
| **SRV-2** | Create Client Handler Threads | Backend | Server can handle multiple concurrent clients. | Done |
| **CLI-1** | Basic "Ping" Client | Client | A simple client can connect and send a string. | Done |

### Retrospective (Sprint 1)
*   **What went well**: The Java `ServerSocket` implementation was straightforward. Using a separate thread for each client (`ClientHandler`) allowed successful concurrent connections immediately.
*   **Challenges**: Deciding on a message delimiter. I chose `\n` (newline) to keep it simple and readable.
*   **Improvements**: Need to rigorously handle `IOException` when a client disconnects abruptly to avoid server crashes.

---

## Sprint 2: Sensor Simulation & Data Flow
**Goal**: Implement the business logic for Sensor Nodes and enable data reporting.


### Issues & Tasks
| Issue ID | Task Description | Type | Definition of Done | Status |
| :--- | :--- | :--- | :--- | :--- |
| **SEN-1** | Design Sensor & Actuator Interfaces | Design | `Sensor` and `Actuator` Java interfaces created. | Done |
| **SEN-2** | Implement Concrete Sensors | Backend | Classes for Temp, Hum, Soil, etc., with random value simulation. | Done |
| **SEN-3** | Implement Sensor Node Logic | Backend | Node connects, logs in, and pushes `DATA` messages every 5s. | Done |
| **NET-1** | Implement Message Parsing | Shared | `Message.java` class to parse `KEY=VALUE` strings. | Done |

### Retrospective (Sprint 2)
*   **What went well**: The Interface-based design made it very easy to add new sensor types (like CO2) without changing the main node logic.
*   **Challenges**: Parsing the raw strings was tricky with regex. I had to ensure the pipe `|` character was escaped correctly.
*   **Improvements**: The Sensor Node currently crashes if the server isn't running. I need to add reconnection logic in the next sprint.

---

## Sprint 3: Control & Reliability
**Goal**: Build the user interface (Control Panel) and ensure system robustness.


### Issues & Tasks
| Issue ID | Task Description | Type | Definition of Done | Status |
| :--- | :--- | :--- | :--- | :--- |
| **UI-1** | Build Control Panel CLI | Frontend | Interactive menu to list greenhouses and select nodes. | Done |
| **UI-2** | Visualize Sensor Data | Frontend | Screen clears and updates with live data from server. | Done |
| **CMD-1** | Implement Command Logic | Backend | Control Panel sends `CMD`, Server routes it, Sensor executes it. | Done |
| **REL-1** | Add Auto-Reconnection | Reliability | Clients retry connection loop if socket fails. | Done |
| **DOC-1** | Finalize Javadoc & Readme | Docs | All public methods documented; User guide created. | Done |

### Retrospective (Sprint 3)
*   **What went well**: The `CMD` flow worked perfectly because of the stateful registry I built in Sprint 1. The user experience in the CLI is smooth.
*   **Challenges**: Handling the asynchronous nature of incoming messages while waiting for user input in the console. I used a separate listener thread for messages.
*   **Conclusion**: The project is feature-complete and meets all requirements.
