package com.smarthome.patterns.observer;

import com.smarthome.patterns.observer.events.DeviceEvent;

@FunctionalInterface
public interface DeviceObserver {
    void onDeviceChanged(DeviceEvent event);
}
