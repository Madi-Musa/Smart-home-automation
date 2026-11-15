package com.smarthome.patterns.facade;

import com.smarthome.patterns.adapter.LampAdapter;
import com.smarthome.patterns.adapter.LegacyLamp;
import com.smarthome.patterns.builder.SmartHome;
import com.smarthome.patterns.facade.control.DefaultSmartHomeController;
import com.smarthome.patterns.factory.device.SmartLight;
import com.smarthome.patterns.factory.device.Thermostat;
import com.smarthome.patterns.observer.DeviceEventManager;
import com.smarthome.patterns.observer.events.DeviceEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Facade: simplified commands and night mode")
class FacadeTest {

    private final SmartLight light = new SmartLight("light", "Light");
    private final Thermostat thermostat = new Thermostat("heat", "Heating");
    private final LampAdapter lamp = new LampAdapter("lamp", "Legacy lamp", new LegacyLamp());
    private final DeviceEventManager events = new DeviceEventManager();
    private final SmartHome home = new SmartHome("Test", List.of(light, thermostat, lamp));
    private final DefaultSmartHomeController controller = new DefaultSmartHomeController(home, events);
    private final SmartHomeFacade facade = new SmartHomeFacade(home, controller);

    @Test
    @DisplayName("Facade Should Control Devices")
    void facadeShouldControlDevices() {
        LampAdapter lamp = new LampAdapter(
                "L01", "Bedroom Lamp", new LegacyLamp()
        );

        SmartHome home = new SmartHome(
                "Test Home", List.of(lamp)
        );

        SmartHomeFacade facade = new SmartHomeFacade(home);

        facade.turnOn("L01");
        assertTrue(lamp.isOn());

        facade.turnOff("L01");
        assertFalse(lamp.isOn());
    }

    @Test
    @DisplayName("Night Mode Should Update Devices")
    void nightModeShouldUpdateDevices() {
        LampAdapter lamp = new LampAdapter(
                "L01", "Bedroom Lamp", new LegacyLamp()
        );

        Thermostat thermostat = new Thermostat(
                "T01", "Kitchen Thermostat"
        );

        SmartHome home = new SmartHome(
                "Test Home", List.of(lamp, thermostat)
        );

        SmartHomeFacade facade = new SmartHomeFacade(home);

        facade.turnOn("L01");
        facade.activateNightMode("L01", "T01");

        assertFalse(lamp.isOn());
        assertTrue(thermostat.isOn());
        assertEquals(19.0, thermostat.getTemperature());
    }

    @Test
    @DisplayName("Facade Rejects Controller For Different Home")
    void facadeRejectsControllerForDifferentHome() {
        SmartHome firstHome = new SmartHome(
                "Home 1",
                List.of(new LampAdapter("L1", "Lamp 1", new LegacyLamp()))
        );

        SmartHome secondHome = new SmartHome(
                "Home 2",
                List.of(new LampAdapter("L2", "Lamp 2", new LegacyLamp()))
        );

        DefaultSmartHomeController wrongController =
                new DefaultSmartHomeController(
                        secondHome,
                        new DeviceEventManager()
                );

        assertThrows(IllegalArgumentException.class,
                () -> new SmartHomeFacade(firstHome, wrongController));
    }

    @Test
    @DisplayName("Invalid Night Mode Does Not Partially Change Devices")
    void invalidNightModeDoesNotPartiallyChangeDevices() {
        facade.turnOn("lamp");
        var received = new ArrayList<DeviceEvent>();
        events.subscribe(received::add);
        assertThrows(IllegalArgumentException.class, () -> facade.activateNightMode("lamp", "light"));
        assertThrows(IllegalArgumentException.class, () -> facade.activateNightMode("heat", "heat"));
        assertThrows(IllegalArgumentException.class, () -> facade.activateNightMode("lamp", "missing"));
        assertTrue(lamp.isOn());
        assertFalse(thermostat.isOn());
        assertTrue(received.isEmpty());
    }
}
