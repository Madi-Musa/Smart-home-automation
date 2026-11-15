package com.smarthome.patterns.facade.control;

import com.smarthome.patterns.factory.device.SmartDevice;
import java.util.List;

public interface SmartHomeController {

    void turnOn(String deviceId);

    void turnOff(String deviceId);

    void setTemperature(String deviceId, double temperature);

    List<SmartDevice> getDevices();
}
