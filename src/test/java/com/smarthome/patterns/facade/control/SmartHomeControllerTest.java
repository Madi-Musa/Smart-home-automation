package com.smarthome.patterns.facade.control;

import com.smarthome.patterns.builder.SmartHome;
import com.smarthome.patterns.factory.device.SmartLight;
import com.smarthome.patterns.factory.device.Thermostat;
import com.smarthome.patterns.observer.DeviceEventManager;
import com.smarthome.patterns.observer.events.DeviceEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Controller: state changes, validation and events")
class SmartHomeControllerTest {

    private final SmartLight light = new SmartLight("light", "Light");
    private final Thermostat thermostat = new Thermostat("heat", "Heating");
    private final DeviceEventManager events = new DeviceEventManager();
    private final DefaultSmartHomeController controller = new DefaultSmartHomeController(
            new SmartHome("Test", List.of(light, thermostat)), events);

    @Test
    @DisplayName("Unknown Device Is Rejected Without Notification")
    void unknownDeviceIsRejectedWithoutNotification() {
        AtomicInteger calls = new AtomicInteger();
        events.subscribe(device -> calls.incrementAndGet());
        assertThrows(IllegalArgumentException.class, () -> controller.turnOn("missing"));
        assertEquals(0, calls.get());
    }

    @Test
    @DisplayName("Repeated And Invalid Temperature Commands Do Not Publish Events")
    void repeatedAndInvalidTemperatureCommandsDoNotPublishEvents() {
        var received = new ArrayList<DeviceEvent>();
        events.subscribe(received::add);
        controller.setTemperature("heat", 22.0);
        assertThrows(IllegalArgumentException.class, () -> controller.setTemperature("heat", Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> controller.setTemperature("heat", 31));
        assertThrows(IllegalArgumentException.class, () -> controller.setTemperature("light", 19));
        assertThrows(IllegalArgumentException.class, () -> controller.setTemperature("missing", 19));
        assertEquals(22.0, thermostat.getTemperature());
        assertTrue(received.isEmpty());
    }

    @Test
    @DisplayName("Null Controller Dependencies Are Rejected")
    void nullControllerDependenciesAreRejected() {
        assertThrows(NullPointerException.class, () -> new DefaultSmartHomeController(null, events));
        assertThrows(NullPointerException.class,
                () -> new DefaultSmartHomeController(new SmartHome("Home", List.of()), null));
    }

    @Test
    @DisplayName("Repeated Power Commands Should Not Publish Duplicate Events")
    void repeatedPowerCommandsShouldNotPublishDuplicateEvents() {
        List<DeviceEvent> received = new ArrayList<>();
        events.subscribe(received::add);

        controller.turnOff("light");
        controller.turnOn("light");
        controller.turnOn("light");
        controller.turnOff("light");
        controller.turnOff("light");

        assertEquals(List.of(true, false), received.stream().map(DeviceEvent::on).toList());
    }

    @Test
    @DisplayName("Actual Device Command Failure Must Still Propagate")
    void actualDeviceCommandFailureMustStillPropagate() {
        IllegalStateException deviceFailure = new IllegalStateException("Device connection lost");
        SmartLight brokenLight = new SmartLight("broken", "Broken light") {
            @Override
            public void turnOn() {
                throw deviceFailure;
            }
        };
        List<DeviceEvent> received = new ArrayList<>();
        events.subscribe(received::add);
        DefaultSmartHomeController brokenController = new DefaultSmartHomeController(
                new SmartHome("Home", List.of(brokenLight)), events);

        assertSame(deviceFailure,
                assertThrows(IllegalStateException.class, () -> brokenController.turnOn("broken")));
        assertFalse(brokenLight.isOn());
        assertTrue(received.isEmpty());
        assertTrue(events.drainFailures().isEmpty());
    }
}
