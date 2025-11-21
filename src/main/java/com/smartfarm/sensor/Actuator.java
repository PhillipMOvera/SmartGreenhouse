package com.smartfarm.sensor;

/**
 * Defines the behavior of an actuator in the Smart Farm system.
 * <p>
 * An actuator is a device that can perform an action or control a mechanism,
 * such as a fan, heater, or sprinkler. It has a state (e.g., ON/OFF) and a unique ID.
 * </p>
 */
public interface Actuator {
    /**
     * Gets the generic type of the actuator (e.g., "FAN", "HEATER").
     * @return The actuator type.
     */
    String getType();

    /**
     * Gets the unique identifier for this specific actuator instance (e.g., "FAN_0").
     * @return The unique ID.
     */
    String getId();

    /**
     * Sets the unique identifier for this actuator.
     * @param id The unique ID to assign.
     */
    void setId(String id);

    /**
     * Gets the current status of the actuator ("ON", "OFF", "OPEN", "CLOSED").
     * @return The current status string.
     */
    String getStatus();

    /**
     * Updates the status of the actuator.
     * @param status The new status to set.
     */
    void setStatus(String status);
}
