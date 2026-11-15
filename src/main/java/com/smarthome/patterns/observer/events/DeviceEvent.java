package com.smarthome.patterns.observer.events;

import com.smarthome.patterns.factory.device.SmartDevice;
import com.smarthome.patterns.factory.device.Thermostat;
import java.util.Objects;

/** Immutable device state captured when a change occurs. */
public record DeviceEvent(String id, String name, boolean on,
                          Double temperature, Type type) {
    public enum Type { POWER_CHANGED, TEMPERATURE_CHANGED }

    public DeviceEvent {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(type, "type");
    }

    public static DeviceEvent powerChanged(SmartDevice device) {
        Objects.requireNonNull(device, "device");
        return new DeviceEvent(device.getId(), device.getName(), device.isOn(),
                device instanceof Thermostat thermostat ? thermostat.getTemperature() : null,
                Type.POWER_CHANGED);
    }

    public static DeviceEvent temperatureChanged(Thermostat thermostat) {
        Objects.requireNonNull(thermostat, "thermostat");
        return new DeviceEvent(thermostat.getId(), thermostat.getName(), thermostat.isOn(),
                thermostat.getTemperature(), Type.TEMPERATURE_CHANGED);
    }
}
