package com.smarthome.integration;

import com.smarthome.patterns.builder.SmartHome;
import com.smarthome.patterns.adapter.LampAdapter;
import com.smarthome.patterns.adapter.LegacyLamp;
import com.smarthome.patterns.factory.device.Thermostat;
import com.smarthome.patterns.facade.SmartHomeFacade;
import com.smarthome.patterns.facade.control.DefaultSmartHomeController;
import com.smarthome.patterns.observer.DeviceEventManager;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FacadeObserverIntegrationTest {

    @Test
    void facadeShouldNotifyObservers() {

        LampAdapter lamp = new LampAdapter(
                "L01", "Bedroom Lamp", new LegacyLamp()
        );

        Thermostat thermostat = new Thermostat(
                "T01", "Kitchen Thermostat"
        );

        SmartHome home = new SmartHome(
                "Test Home", List.of(lamp, thermostat)
        );

        DeviceEventManager events = new DeviceEventManager();
        List<String> notifications = new ArrayList<>();

        events.subscribe(event ->
                notifications.add(
                        event.id() + ":" + event.type() + ":" + event.on()
                )
        );

        DefaultSmartHomeController controller =
                new DefaultSmartHomeController(home, events);

        SmartHomeFacade facade =
                new SmartHomeFacade(home, controller);

        facade.turnOn("L01");
        facade.activateNightMode("L01", "T01");

        assertFalse(lamp.isOn());
        assertTrue(thermostat.isOn());
        assertEquals(19.0, thermostat.getTemperature());

        assertEquals(
                List.of(
                        "L01:POWER_CHANGED:true",
                        "L01:POWER_CHANGED:false",
                        "T01:POWER_CHANGED:true",
                        "T01:TEMPERATURE_CHANGED:true"
                ),
                notifications
        );
    }

    @Test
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
}
