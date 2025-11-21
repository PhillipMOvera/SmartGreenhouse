package com.smartfarm.sensor;

/**
 * Defines the behavior of a sensor in the Smart Farm system.
 * <p>
 * A sensor measures environmental data (e.g., temperature, humidity) and
 * provides its current reading. It has a unique ID and a type.
 * </p>
 */
public interface Sensor {
    /**
     * Gets the generic type of the sensor (e.g., "TEMP", "HUM").
     * @return The sensor type.
     */
    String getType();

    /**
     * Gets the unique identifier for this specific sensor instance (e.g., "TEMP_0").
     * @return The unique ID.
     */
    String getId();

    /**
     * Sets the unique identifier for this sensor.
     * @param id The unique ID to assign.
     */
    void setId(String id);

    /**
     * Gets the current measured value.
     * @return The sensor reading.
     */
    double getValue();

    /**
     * Simulates a new reading update.
     * <p>
     * In a real system, this would read from hardware.
     * In this simulation, it may adjust the value slightly to simulate change.
     * </p>
     */
    void update();
}
