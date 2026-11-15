package com.smarthome.patterns.factory;

import com.smarthome.patterns.factory.device.SmartDevice;
import com.smarthome.patterns.factory.device.SmartLight;
import com.smarthome.patterns.factory.device.Thermostat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Factory Method: creating smart devices")
class FactoryMethodTest {

    @Test
    @DisplayName("Should Create Smart Light")
    void shouldCreateSmartLight() {
        DeviceFactory factory = new SmartLightFactory();

        SmartDevice device = factory.createDevice(
                "L01", "Living Room Light"
        );

        assertInstanceOf(SmartLight.class, device);
        assertEquals("L01", device.getId());
        assertEquals("Living Room Light", device.getName());
        assertFalse(device.isOn());
    }

    @Test
    @DisplayName("Should Create Thermostat")
    void shouldCreateThermostat() {
        DeviceFactory factory = new ThermostatFactory();

        SmartDevice device = factory.createDevice(
                "T01", "Bedroom Thermostat"
        );

        assertInstanceOf(Thermostat.class, device);
        assertEquals("T01", device.getId());
        assertEquals("Bedroom Thermostat", device.getName());
        assertFalse(device.isOn());
    }

    @Test
    @DisplayName("Should Create And Turn On Device")
    void shouldCreateAndTurnOnDevice() {
        DeviceFactory factory = new SmartLightFactory();

        SmartDevice device = factory.createAndTurnOn(
                "L02", "Kitchen Light"
        );

        assertTrue(device.isOn());
    }
}
