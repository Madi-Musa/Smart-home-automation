package com.smarthome.integration;

import com.smarthome.patterns.adapter.LampAdapter;
import com.smarthome.patterns.adapter.LegacyLamp;
import com.smarthome.patterns.builder.SmartHome;
import com.smarthome.patterns.facade.SmartHomeFacade;
import com.smarthome.patterns.facade.control.DefaultSmartHomeController;
import com.smarthome.patterns.factory.device.SmartLight;
import com.smarthome.patterns.factory.device.Thermostat;
import com.smarthome.patterns.observer.DeviceEventManager;
import com.smarthome.patterns.observer.events.DeviceEvent;
import com.smarthome.patterns.strategy.AutomationContext;
import com.smarthome.patterns.strategy.AwayModeStrategy;
import com.smarthome.patterns.strategy.HomeModeStrategy;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ObserverResilienceTest {
    private final SmartLight light = new SmartLight("light", "Light");
    private final Thermostat thermostat = new Thermostat("heat", "Heating");
    private final LampAdapter lamp = new LampAdapter("lamp", "Legacy lamp", new LegacyLamp());
    private final DeviceEventManager events = new DeviceEventManager();
    private final SmartHome home = new SmartHome("Test", List.of(light, thermostat, lamp));
    private final DefaultSmartHomeController controller = new DefaultSmartHomeController(home, events);
    private final SmartHomeFacade facade = new SmartHomeFacade(home, controller);

    @Test
    void brokenSubscriberDoesNotInterruptHomeOrAwayMode() {
        var received = new ArrayList<DeviceEvent>();
        events.subscribe(event -> { throw new IllegalStateException("Dashboard unavailable"); });
        events.subscribe(received::add);
        var context = new AutomationContext(facade, new HomeModeStrategy());
        assertDoesNotThrow(context::execute);
        assertTrue(home.getDevices().stream().allMatch(device -> device.isOn()));
        context.setStrategy(new AwayModeStrategy());
        assertDoesNotThrow(context::execute);
        assertTrue(home.getDevices().stream().noneMatch(device -> device.isOn()));
        assertEquals(6, received.size());
        assertEquals(6, events.drainFailures().size());
    }

    @Test
    void brokenSubscriberDoesNotInterruptNightMode() {
        facade.turnOn("lamp");
        events.subscribe(event -> { throw new IllegalStateException("Dashboard unavailable"); });
        assertDoesNotThrow(() -> facade.activateNightMode("lamp", "heat"));
        assertFalse(lamp.isOn());
        assertTrue(thermostat.isOn());
        assertEquals(19.0, thermostat.getTemperature());
        assertEquals(3, events.drainFailures().size());
    }

    @Test
    void nestedChangesAreDeliveredInOrderWithTheirOriginalState() {
        var received = new ArrayList<DeviceEvent>();
        events.subscribe(event -> {
            if (event.on()) {
                controller.turnOff(event.id());
            }
        });
        events.subscribe(received::add);
        controller.turnOn("light");
        assertEquals(List.of(true, false), received.stream().map(DeviceEvent::on).toList());
        assertFalse(light.isOn());
        assertTrue(received.getFirst().on());
    }

    @Test
    void longChainOfNestedChangesDoesNotUseRecursiveDelivery() {
        int[] remaining = {2000};
        int[] delivered = {0};
        events.subscribe(event -> {
            if (remaining[0]-- > 0) {
                if (event.on()) controller.turnOff(event.id());
                else controller.turnOn(event.id());
            }
        });
        events.subscribe(event -> delivered[0]++);
        assertDoesNotThrow(() -> controller.turnOn("lamp"));
        assertEquals(2001, delivered[0]);
        assertTrue(lamp.isOn());
        assertTrue(events.drainFailures().isEmpty());
    }

    @Test
    void nightModePublishesTheFinalTemperatureAsASeparateSnapshot() {
        var received = new ArrayList<DeviceEvent>();
        events.subscribe(received::add);
        facade.activateNightMode("lamp", "heat");
        assertEquals(2, received.size());
        assertEquals(DeviceEvent.Type.POWER_CHANGED, received.getFirst().type());
        assertEquals(22.0, received.getFirst().temperature());
        assertEquals(DeviceEvent.Type.TEMPERATURE_CHANGED, received.getLast().type());
        assertEquals(19.0, received.getLast().temperature());
        facade.setTemperature("heat", 24.0);
        assertEquals(19.0, received.get(1).temperature());
        assertEquals(24.0, received.getLast().temperature());
    }

    @Test
    void repeatedAndInvalidTemperatureCommandsDoNotPublishEvents() {
        var received = new ArrayList<DeviceEvent>();
        events.subscribe(received::add);
        facade.setTemperature("heat", 22.0);
        assertThrows(IllegalArgumentException.class, () -> facade.setTemperature("heat", Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> facade.setTemperature("heat", 31));
        assertThrows(IllegalArgumentException.class, () -> facade.setTemperature("light", 19));
        assertThrows(IllegalArgumentException.class, () -> facade.setTemperature("missing", 19));
        assertEquals(22.0, thermostat.getTemperature());
        assertTrue(received.isEmpty());
    }

    @Test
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
