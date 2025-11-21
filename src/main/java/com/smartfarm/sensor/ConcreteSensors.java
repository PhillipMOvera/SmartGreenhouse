package com.smartfarm.sensor;

import java.util.Random;

/**
 * Container class for concrete implementations of various {@link Sensor} types.
 * <p>
 * This class groups related sensor implementations to keep the project structure clean.
 * Each inner class implements the logic for a specific sensor type (e.g., simulation of values).
 * </p>
 */
public class ConcreteSensors {
    private static final Random random = new Random();

    /**
     * Abstract base class for sensors handling common ID management.
     */
    public abstract static class AbstractSensor implements Sensor {
        protected String id;
        @Override public String getId() { return id; }
        @Override public void setId(String id) { this.id = id; }
    }

    /**
     * Simulates a temperature sensor (in Celsius).
     * Values fluctuate randomly within a realistic range (-10 to 40 C).
     */
    public static class TemperatureSensor extends AbstractSensor {
        private double value = 20.0;
        @Override public String getType() { return "TEMP"; }
        @Override public double getValue() { return Math.round(value * 10.0) / 10.0; }
        @Override public void update() {
            value += (random.nextDouble() - 0.5);
            if (value < -10) value = -10;
            if (value > 40) value = 40;
        }
    }

    /**
     * Simulates a humidity sensor (%).
     * Values fluctuate randomly within a realistic range (0 to 100%).
     */
    public static class HumiditySensor extends AbstractSensor {
        private double value = 50.0;
        @Override public String getType() { return "HUM"; }
        @Override public double getValue() { return Math.round(value * 10.0) / 10.0; }
        @Override public void update() {
            value += (random.nextDouble() - 0.5) * 2;
            if (value < 0) value = 0;
            if (value > 100) value = 100;
        }
    }

    /**
     * Simulates a soil moisture sensor (%).
     * Values fluctuate randomly within a realistic range (0 to 100%).
     */
    public static class SoilMoistureSensor extends AbstractSensor {
        private double value = 60.0;
        @Override public String getType() { return "SOIL"; }
        @Override public double getValue() { return Math.round(value * 10.0) / 10.0; }
        @Override public void update() {
            value += (random.nextDouble() - 0.5);
            if (value < 0) value = 0;
            if (value > 100) value = 100;
        }
    }

    /**
     * Simulates a light sensor (Lux).
     * Values fluctuate randomly within a realistic range (0 to 2000 Lux).
     */
    public static class LightSensor extends AbstractSensor {
        private double value = 500.0; // Lux
        @Override public String getType() { return "LIGHT"; }
        @Override public double getValue() { return Math.round(value); }
        @Override public void update() {
            value += (random.nextDouble() - 0.5) * 10;
            if (value < 0) value = 0;
            if (value > 2000) value = 2000;
        }
    }

    /**
     * Simulates a CO2 sensor (ppm).
     * Values fluctuate randomly within a realistic range (300 to 2000 ppm).
     */
    public static class CO2Sensor extends AbstractSensor {
        private double value = 400.0; // ppm
        @Override public String getType() { return "CO2"; }
        @Override public double getValue() { return Math.round(value); }
        @Override public void update() {
            value += (random.nextDouble() - 0.5) * 5;
            if (value < 300) value = 300;
            if (value > 2000) value = 2000;
        }
    }
}
