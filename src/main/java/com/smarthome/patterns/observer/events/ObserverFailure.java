package com.smarthome.patterns.observer.events;

/** A delivery failure reported separately from device command failures. */
public record ObserverFailure(DeviceEvent event, RuntimeException cause) {}
