package com.smarthome.patterns.strategy;

import com.smarthome.patterns.builder.SmartHome;
import com.smarthome.patterns.facade.control.DefaultSmartHomeController;
import com.smarthome.patterns.factory.device.SmartLight;
import com.smarthome.patterns.factory.device.Thermostat;
import com.smarthome.patterns.observer.DeviceEventManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Strategy: selecting and switching automation modes")
class StrategyTest {

    private final SmartLight light = new SmartLight("light", "Light");
    private final Thermostat thermostat = new Thermostat("heat", "Heating");
    private final DeviceEventManager events = new DeviceEventManager();
    private final DefaultSmartHomeController controller = new DefaultSmartHomeController(
            new SmartHome("Test", List.of(light, thermostat)), events);

    @Test
    @DisplayName("Home And Away Modes Should Switch All Devices")
    void homeAndAwayModesShouldSwitchAllDevices() {
        AutomationContext context = new AutomationContext(controller, new HomeModeStrategy());

        context.execute();
        assertTrue(light.isOn());
        assertTrue(thermostat.isOn());

        context.setStrategy(new AwayModeStrategy());
        context.execute();
        assertFalse(light.isOn());
        assertFalse(thermostat.isOn());
    }

    @Test
    @DisplayName("Custom Strategy Needs No Changes To Context")
    void customStrategyNeedsNoChangesToContext() {
        var context = new AutomationContext(controller, c -> c.turnOn("light"));
        context.execute();
        assertTrue(light.isOn());
        assertFalse(thermostat.isOn());
    }

    @Test
    @DisplayName("Empty Home Is Supported")
    void emptyHomeIsSupported() {
        var empty = new DefaultSmartHomeController(new SmartHome("Empty", List.of()), events);
        assertDoesNotThrow(() -> new AutomationContext(empty, new HomeModeStrategy()).execute());
        assertDoesNotThrow(() -> new AutomationContext(empty, new AwayModeStrategy()).execute());
    }

    @Test
    @DisplayName("Null Strategy Dependencies Are Rejected")
    void nullStrategyDependenciesAreRejected() {
        assertThrows(NullPointerException.class,
                () -> new AutomationContext(null, new HomeModeStrategy()));
        assertThrows(NullPointerException.class, () -> new AutomationContext(controller, null));
        AutomationContext context = new AutomationContext(controller, new HomeModeStrategy());

        assertThrows(NullPointerException.class, () -> context.setStrategy(null));
        context.execute();
        assertTrue(light.isOn());
        assertTrue(thermostat.isOn());
    }
}
