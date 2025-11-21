# Smart Farming System

A distributed IoT simulation for managing Smart Greenhouses. This system consists of a central server, sensor nodes (simulating IoT devices), and control panels (clients for monitoring and control).

## Prerequisites
*   **Java 17** or higher
*   **Maven** (for building)

## How to Build
Open a terminal in the project folder and run:
```bash
mvn package -DskipTests
```
This will compile the code and prepare it for execution.

---

## How to Run
You will need **3 separate terminal windows** to simulate the full system.

### 1. Start the Server
The server is the central hub. It must be started first.
```bash
java -cp target/classes com.smartfarm.server.FarmServer
```

### 2. Start a Sensor Node
A Sensor Node represents a physical device in a greenhouse. It reports data and controls actuators.
**Usage:**
```bash
java -cp target/classes com.smartfarm.sensor.SensorNode <NODE_ID> <GREENHOUSE_ID> <SENSORS> <ACTUATORS>
```

**Example (Greenhouse 1 with Temperature, Humidity, Fan, and Heater):**
```bash
java -cp target/classes com.smartfarm.sensor.SensorNode node1 GH1 TEMP,HUM FAN,HEATER
```

### 3. Start a Control Panel
The Control Panel is the user interface for farmers.
**Usage:**
```bash
java -cp target/classes com.smartfarm.control.ControlPanel <PANEL_ID>
```

**Example:**
```bash
java -cp target/classes com.smartfarm.control.ControlPanel cp1
```

---

## Configuration Reference

### Available Sensors
When starting a Sensor Node, you can list any of the following sensors (comma-separated):

| Code | Description | Unit |
| :--- | :--- | :--- |
| `TEMP` | Temperature Sensor | °C |
| `HUM` | Humidity Sensor | % |
| `SOIL` | Soil Moisture Sensor | % |
| `LIGHT` | Light Intensity Sensor | Lux |
| `CO2` | CO2 Concentration Sensor | ppm |

### Available Actuators
When starting a Sensor Node, you can list any of the following actuators (comma-separated):

| Code | Description | Actions |
| :--- | :--- | :--- |
| `HEATER` | Heater Unit | ON / OFF |
| `FAN` | Ventilation Fan | ON / OFF |
| `WINDOW` | Automated Window | OPEN / CLOSED |
| `SPRINKLER`| Irrigation Sprinkler | ON / OFF |
| `LIGHT_CONTROL` | Artificial Grow Light | ON / OFF |

### Full Example
To run a node with **everything**:
```bash
java -cp target/classes com.smartfarm.sensor.SensorNode super_node GH_MAIN TEMP,HUM,SOIL,LIGHT,CO2 HEATER,FAN,WINDOW,SPRINKLER,LIGHT_CONTROL
```
