package com.smarthome.patterns.facade.control;

import com.smarthome.patterns.builder.SmartHome;
import com.smarthome.patterns.factory.device.SmartDevice;
import com.smarthome.patterns.factory.device.Thermostat;
import com.smarthome.patterns.observer.events.DeviceEvent;
import com.smarthome.patterns.observer.events.DeviceEventPublisher;
import java.util.List;
import java.util.Objects;

public final class DefaultSmartHomeController implements SmartHomeController {
    private final SmartHome home;
    private final DeviceEventPublisher publisher;

    public DefaultSmartHomeController(SmartHome home, DeviceEventPublisher publisher) {
        this.home = Objects.requireNonNull(home, "home");
        this.publisher = Objects.requireNonNull(publisher, "publisher");
    }

    @Override
    public void turnOn(String deviceId) {
        setPower(deviceId, true);
    }

    @Override
    public void turnOff(String deviceId) {
        setPower(deviceId, false);
    }

    private void setPower(String deviceId, boolean on) {
        SmartDevice device = home.getDeviceById(Objects.requireNonNull(deviceId, "deviceId"));
        if (device.isOn() == on) {
            return;
        }
        if (on) {
            device.turnOn();
        } else {
            device.turnOff();
        }
        publisher.notifyDeviceChanged(DeviceEvent.powerChanged(device));
    }

    @Override
    public void setTemperature(String deviceId, double temperature) {
        SmartDevice device = home.getDeviceById(Objects.requireNonNull(deviceId, "deviceId"));
        if (!(device instanceof Thermostat thermostat)) {
            throw new IllegalArgumentException("Device is not a thermostat: " + deviceId);
        }
        if (thermostat.getTemperature() == temperature) {
            return;
        }
        thermostat.setTemperature(temperature);
        publisher.notifyDeviceChanged(DeviceEvent.temperatureChanged(thermostat));
    }

    @Override
    public List<SmartDevice> getDevices() {
        return home.getDevices();
    }
}
