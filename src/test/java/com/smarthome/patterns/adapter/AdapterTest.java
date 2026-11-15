package com.smarthome.patterns.adapter;

import com.smarthome.patterns.factory.device.SmartDevice;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Adapter: controlling legacy equipment")
class AdapterTest {

    @Test
    @DisplayName("Adapter Should Control Legacy Lamp")
    void adapterShouldControlLegacyLamp() {
        LegacyLamp legacy = new LegacyLamp();
        LampAdapter lamp = new LampAdapter(
                "L01", "Bedroom Lamp", legacy
        );

        lamp.turnOn();
        assertTrue(legacy.hasPower());

        lamp.turnOff();
        assertFalse(legacy.hasPower());
    }

    @Test
    @DisplayName("Adapter Should Reflect Changes Made Through Legacy Interface")
    void adapterShouldReflectChangesMadeThroughLegacyInterface() {
        LegacyLamp legacy = new LegacyLamp();
        SmartDevice adapter = new LampAdapter("L01", "Legacy lamp", legacy);

        legacy.switchOn();
        assertTrue(adapter.isOn());
        legacy.switchOff();
        assertFalse(adapter.isOn());
    }

    @Test
    @DisplayName("Adapter Should Reject Invalid Configuration")
    void adapterShouldRejectInvalidConfiguration() {
        assertAll(
                () -> assertThrows(NullPointerException.class,
                        () -> new LampAdapter(null, "Lamp", new LegacyLamp())),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new LampAdapter(" ", "Lamp", new LegacyLamp())),
                () -> assertThrows(NullPointerException.class,
                        () -> new LampAdapter("L01", null, new LegacyLamp())),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new LampAdapter("L01", " ", new LegacyLamp())),
                () -> assertThrows(NullPointerException.class,
                        () -> new LampAdapter("L01", "Lamp", null))
        );
    }
}
