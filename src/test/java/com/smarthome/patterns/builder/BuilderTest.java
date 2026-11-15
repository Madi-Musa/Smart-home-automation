package com.smarthome.patterns.builder;

import com.smarthome.patterns.factory.device.SmartDevice;
import com.smarthome.patterns.factory.device.SmartLight;
import com.smarthome.patterns.factory.device.Thermostat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Builder: assembling and protecting a home")
class BuilderTest {

    @Test
    @DisplayName("Should Build Home With Devices")
    void shouldBuildHomeWithDevices() {
        SmartDevice light = new SmartLight("L01", "Living Room Light");
        SmartDevice thermostat = new Thermostat("T01", "Thermostat");

        SmartHome home = new SmartHomeBuilder()
                .withName("My Smart Home")
                .addDevice(light)
                .addDevice(thermostat)
                .build();

        assertEquals("My Smart Home", home.getName());
        assertEquals(2, home.getDevices().size());
        assertSame(light, home.getDeviceById("L01"));
    }

    @Test
    @DisplayName("Should Reject Duplicate Device Ids")
    void shouldRejectDuplicateDeviceIds() {
        SmartHomeBuilder builder = new SmartHomeBuilder()
                .withName("My Smart Home")
                .addDevice(new SmartLight("L01", "First Light"));

        assertThrows(IllegalArgumentException.class, () ->
                builder.addDevice(new SmartLight("L01", "Second Light"))
        );
    }

    @Test
    @DisplayName("Should Require Home Name")
    void shouldRequireHomeName() {
        SmartHomeBuilder builder = new SmartHomeBuilder()
                .addDevice(new SmartLight("L01", "Living Room Light"));

        assertThrows(IllegalStateException.class, builder::build);
    }

    @Test
    @DisplayName("Should Reject Blank Home Name")
    void shouldRejectBlankHomeName() {
        assertThrows(IllegalArgumentException.class, () ->
                new SmartHomeBuilder().withName("   ")
        );
    }

    @Test
    @DisplayName("Direct Smart Home Rejects Duplicate Ids")
    void directSmartHomeRejectsDuplicateIds() {
        assertThrows(IllegalArgumentException.class,
                () -> new SmartHome("Test", List.of(
                        new SmartLight("L01", "First Light"),
                        new SmartLight("L01", "Second Light")
                )));
    }

    @Test
    @DisplayName("Should Keep Built Home Independent From Builder Changes")
    void shouldKeepBuiltHomeIndependentFromBuilderChanges() {
        SmartLight firstLight = new SmartLight("L01", "First light");
        SmartHomeBuilder builder = new SmartHomeBuilder().withName("Original").addDevice(firstLight);
        SmartHome original = builder.build();

        SmartHome extended = builder.withName("Extended")
                .addDevice(new SmartLight("L02", "Second light")).build();

        assertEquals("Original", original.getName());
        assertEquals(List.of(firstLight), original.getDevices());
        assertEquals("Extended", extended.getName());
        assertEquals(2, extended.getDevices().size());
    }

    @Test
    @DisplayName("Should Prevent External Changes To Built Device List")
    void shouldPreventExternalChangesToBuiltDeviceList() {
        SmartHome home = new SmartHomeBuilder().withName("Home")
                .addDevice(new SmartLight("L01", "Light")).build();

        assertThrows(UnsupportedOperationException.class,
                () -> home.getDevices().add(new SmartLight("L02", "Another light")));
        assertEquals(1, home.getDevices().size());
    }

    @Test
    @DisplayName("Should Reject Null Device")
    void shouldRejectNullDevice() {
        SmartHomeBuilder builder = new SmartHomeBuilder().withName("Home");

        assertThrows(NullPointerException.class, () -> builder.addDevice(null));
        assertTrue(builder.build().getDevices().isEmpty());
    }
}
