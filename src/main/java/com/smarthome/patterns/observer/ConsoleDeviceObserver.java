package com.smarthome.patterns.observer;

import com.smarthome.patterns.observer.events.DeviceEvent;
import java.util.Locale;

public final class ConsoleDeviceObserver implements DeviceObserver {
    @Override
    public void onDeviceChanged(DeviceEvent event) {
        if (event.type() == DeviceEvent.Type.TEMPERATURE_CHANGED) {
            System.out.printf(Locale.ROOT, "[Observer] %s: temperature = %.1f°C%n",
                    event.name(), event.temperature());
        } else {
            System.out.printf("[Observer] %s: %s%n", event.name(), event.on() ? "ON" : "OFF");
        }
    }
}
