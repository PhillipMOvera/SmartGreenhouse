package com.smartfarm.sensor;

/**
 * Container class for concrete implementations of various {@link Actuator} types.
 * <p>
 * Groups related actuator implementations. Each inner class maintains its own state
 * (e.g., "ON"/"OFF" or "OPEN"/"CLOSED") and implements the {@link Actuator} interface.
 * </p>
 */
public class ConcreteActuators {
    
    /**
     * Abstract base class for actuators handling common ID management.
     */
    public abstract static class AbstractActuator implements Actuator {
        protected String id;
        @Override public String getId() { return id; }
        @Override public void setId(String id) { this.id = id; }
    }

    /**
     * Represents a Heater actuator.
     * Status: "ON" or "OFF".
     */
    public static class HeaterActuator extends AbstractActuator {
        private String status = "OFF";
        @Override public String getType() { return "HEATER"; }
        @Override public String getStatus() { return status; }
        @Override public void setStatus(String status) { this.status = status; }
    }

    /**
     * Represents a Fan actuator.
     * Status: "ON" or "OFF".
     */
    public static class FanActuator extends AbstractActuator {
        private String status = "OFF";
        @Override public String getType() { return "FAN"; }
        @Override public String getStatus() { return status; }
        @Override public void setStatus(String status) { this.status = status; }
    }

    /**
     * Represents a Window actuator.
     * Status: "OPEN" or "CLOSED".
     */
    public static class WindowActuator extends AbstractActuator {
        private String status = "CLOSED";
        @Override public String getType() { return "WINDOW"; }
        @Override public String getStatus() { return status; }
        @Override public void setStatus(String status) { this.status = status; }
    }

    /**
     * Represents a Sprinkler actuator.
     * Status: "ON" or "OFF".
     */
    public static class SprinklerActuator extends AbstractActuator {
        private String status = "OFF";
        @Override public String getType() { return "SPRINKLER"; }
        @Override public String getStatus() { return status; }
        @Override public void setStatus(String status) { this.status = status; }
    }
    
    /**
     * Represents a Light actuator (for controlling lighting).
     * Status: "ON" or "OFF".
     * Note: Type is "LIGHT_CONTROL" to distinguish from the "LIGHT" sensor.
     */
    public static class LightActuator extends AbstractActuator {
        private String status = "OFF";
        @Override public String getType() { return "LIGHT_CONTROL"; } 
        @Override public String getStatus() { return status; }
        @Override public void setStatus(String status) { this.status = status; }
    }
}
