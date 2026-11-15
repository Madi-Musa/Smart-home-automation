package com.smarthome.integration;

import com.smarthome.patterns.adapter.LampAdapter;
import com.smarthome.patterns.adapter.LegacyLamp;
import com.smarthome.patterns.builder.SmartHome;
import com.smarthome.patterns.builder.SmartHomeBuilder;
import com.smarthome.patterns.facade.SmartHomeFacade;
import com.smarthome.patterns.facade.control.DefaultSmartHomeController;
import com.smarthome.patterns.factory.DeviceFactory;
import com.smarthome.patterns.factory.SmartLightFactory;
import com.smarthome.patterns.factory.ThermostatFactory;
import com.smarthome.patterns.factory.device.SmartDevice;
import com.smarthome.patterns.factory.device.SmartLight;
import com.smarthome.patterns.factory.device.Thermostat;
import com.smarthome.patterns.observer.DeviceEventManager;
import com.smarthome.patterns.observer.events.DeviceEvent;
import com.smarthome.patterns.strategy.AutomationContext;
import com.smarthome.patterns.strategy.AwayModeStrategy;
import com.smarthome.patterns.strategy.HomeModeStrategy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Integration: collaboration between design patterns")
class SmartHomeIntegrationTest {

    private final SmartLight light = new SmartLight("light", "Light");
    private final Thermostat thermostat = new Thermostat("heat", "Heating");
    private final LampAdapter lamp = new LampAdapter("lamp", "Legacy lamp", new LegacyLamp());
    private final DeviceEventManager events = new DeviceEventManager();
    private final SmartHome home = new SmartHome("Test", List.of(light, thermostat, lamp));
    private final DefaultSmartHomeController controller = new DefaultSmartHomeController(home, events);
    private final SmartHomeFacade facade = new SmartHomeFacade(home, controller);

    @Test
    @DisplayName("Runtime Strategy Switch Changes Devices And Notifies Observers")
    void runtimeStrategySwitchChangesDevicesAndNotifiesObservers() {
        DefaultSmartHomeController controller = new DefaultSmartHomeController(
                new SmartHome("Two devices", List.of(light, thermostat)), events);
        List<String> changes = new ArrayList<>();
        events.subscribe(event -> changes.add(event.id() + ":" + event.on()));
        var context = new AutomationContext(controller, new HomeModeStrategy());
        context.execute();
        assertTrue(light.isOn());
        assertTrue(thermostat.isOn());
        context.execute();
        assertEquals(2, changes.size());
        context.setStrategy(new AwayModeStrategy());
        context.execute();
        assertFalse(light.isOn());
        assertFalse(thermostat.isOn());
        assertEquals(List.of("light:true", "heat:true", "light:false", "heat:false"), changes);
    }

    @Test
    @DisplayName("Facade Should Notify Observers")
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
    @DisplayName("Broken Subscriber Does Not Interrupt Home Or Away Mode")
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
    @DisplayName("Broken Subscriber Does Not Interrupt Night Mode")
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
    @DisplayName("Nested Changes Are Delivered In Order With Their Original State")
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
    @DisplayName("Night Mode Publishes The Final Temperature As A Separate Snapshot")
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
    @DisplayName("All Six Patterns Should Work In One Home")
    void allSixPatternsShouldWorkInOneHome() {
        DeviceFactory lightFactory = new SmartLightFactory();
        DeviceFactory thermostatFactory = new ThermostatFactory();
        SmartDevice createdLight = lightFactory.createDevice("L01", "Light");
        Thermostat createdThermostat = (Thermostat) thermostatFactory.createDevice("T01", "Heating");
        LegacyLamp legacy = new LegacyLamp();
        LampAdapter adaptedLamp = new LampAdapter("LEG01", "Legacy lamp", legacy);
        SmartHome builtHome = new SmartHomeBuilder().withName("Integrated home")
                .addDevice(createdLight).addDevice(createdThermostat).addDevice(adaptedLamp).build();
        DeviceEventManager publisher = new DeviceEventManager();
        List<DeviceEvent> received = new ArrayList<>();
        publisher.subscribe(received::add);
        SmartHomeFacade integratedFacade = new SmartHomeFacade(builtHome,
                new DefaultSmartHomeController(builtHome, publisher));
        AutomationContext automation = new AutomationContext(integratedFacade, new HomeModeStrategy());

        automation.execute();
        assertTrue(builtHome.getDevices().stream().allMatch(SmartDevice::isOn));
        assertTrue(legacy.hasPower());
        integratedFacade.activateNightMode("LEG01", "T01");
        assertFalse(legacy.hasPower());
        assertTrue(createdThermostat.isOn());
        assertEquals(19.0, createdThermostat.getTemperature());
        automation.setStrategy(new AwayModeStrategy());
        automation.execute();

        assertEquals(3, builtHome.getDevices().size());
        assertTrue(builtHome.getDevices().stream().noneMatch(SmartDevice::isOn));
        assertEquals(7, received.size());
        assertEquals(6, received.stream().filter(event -> event.type() == DeviceEvent.Type.POWER_CHANGED).count());
        assertEquals(1, received.stream().filter(event -> event.type() == DeviceEvent.Type.TEMPERATURE_CHANGED).count());
        assertTrue(publisher.drainFailures().isEmpty());
    }
}
