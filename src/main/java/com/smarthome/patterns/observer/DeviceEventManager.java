package com.smarthome.patterns.observer;

import com.smarthome.patterns.observer.events.DeviceEvent;
import com.smarthome.patterns.observer.events.DeviceEventPublisher;
import com.smarthome.patterns.observer.events.ObserverFailure;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class DeviceEventManager implements DeviceEventPublisher {
    private final Set<DeviceObserver> observers = new LinkedHashSet<>();
    private final Deque<Notification> pending = new ArrayDeque<>();
    private final List<ObserverFailure> failures = new ArrayList<>();
    private boolean dispatching;

    private record Notification(DeviceEvent event, List<DeviceObserver> subscribers) {}

    public void subscribe(DeviceObserver observer) {
        observers.add(Objects.requireNonNull(observer, "observer"));
    }

    public void unsubscribe(DeviceObserver observer) {
        observers.remove(Objects.requireNonNull(observer, "observer"));
    }

    @Override
    public void notifyDeviceChanged(DeviceEvent event) {
        Objects.requireNonNull(event, "event");
        pending.addLast(new Notification(event, List.copyOf(observers)));
        if (dispatching) {
            return;
        }
        dispatching = true;
        try {
            while (!pending.isEmpty()) {
                Notification notification = pending.removeFirst();
                for (DeviceObserver observer : notification.subscribers()) {
                    try {
                        observer.onDeviceChanged(notification.event());
                    } catch (RuntimeException exception) {
                        failures.add(new ObserverFailure(notification.event(), exception));
                    }
                }
            }
        } finally {
            dispatching = false;
            pending.clear();
        }
    }

    /** Returns and clears delivery failures without interrupting device control. */
    public List<ObserverFailure> drainFailures() {
        List<ObserverFailure> result = List.copyOf(failures);
        failures.clear();
        return result;
    }
}
