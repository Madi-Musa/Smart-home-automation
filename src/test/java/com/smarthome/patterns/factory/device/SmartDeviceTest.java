package com.smarthome.patterns.factory.device;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Devices: identity validation and temperature limits")
class SmartDeviceTest {

    private final Thermostat thermostat = new Thermostat("heat", "Heating");

    @Test
    @DisplayName("Null Device Ids Are Rejected")
    void nullDeviceIdsAreRejected() {
        assertThrows(NullPointerException.class,
                () -> new SmartLight(null, "Light"));

        assertThrows(NullPointerException.class,
                () -> new Thermostat(null, "Heating"));
    }

    @Test
    @DisplayName("Thermostat Rejects Na N")
    void thermostatRejectsNaN() {
        assertThrows(IllegalArgumentException.class,
                () -> thermostat.setTemperature(Double.NaN));
    }

    @Test
    @DisplayName("Thermostat Should Accept Both Temperature Boundaries")
    void thermostatShouldAcceptBothTemperatureBoundaries() {
        thermostat.setTemperature(16.0);
        assertEquals(16.0, thermostat.getTemperature());

        thermostat.setTemperature(30.0);
        assertEquals(30.0, thermostat.getTemperature());
    }

    @Test
    @DisplayName("Thermostat Should Reject Invalid Temperatures Without Changing State")
    void thermostatShouldRejectInvalidTemperaturesWithoutChangingState() {
        for (double value : new double[] {15.9, 30.1, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class,
                    () -> thermostat.setTemperature(value), "Invalid temperature: " + value);
            assertEquals(22.0, thermostat.getTemperature());
        }
    }

    @Test
    @DisplayName("Devices Should Reject Blank Ids And Names")
    void devicesShouldRejectBlankIdsAndNames() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> new SmartLight(" ", "Light")),
                () -> assertThrows(IllegalArgumentException.class, () -> new SmartLight("L01", " ")),
                () -> assertThrows(IllegalArgumentException.class, () -> new Thermostat(" ", "Heating")),
                () -> assertThrows(IllegalArgumentException.class, () -> new Thermostat("T01", " "))
        );
    }
}
