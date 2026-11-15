package com.smarthome.patterns.observer.events;

@FunctionalInterface
public interface DeviceEventPublisher {

    void notifyDeviceChanged(DeviceEvent event);
}
