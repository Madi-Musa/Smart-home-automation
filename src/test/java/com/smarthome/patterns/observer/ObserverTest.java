package com.smarthome.patterns.observer;

import com.smarthome.patterns.adapter.LampAdapter;
import com.smarthome.patterns.adapter.LegacyLamp;
import com.smarthome.patterns.builder.SmartHome;
import com.smarthome.patterns.facade.control.DefaultSmartHomeController;
import com.smarthome.patterns.factory.device.SmartLight;
import com.smarthome.patterns.observer.events.DeviceEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Observer: subscriptions, delivery and failures")
class ObserverTest {

    private final SmartLight light = new SmartLight("light", "Light");
    private final LampAdapter lamp = new LampAdapter("lamp", "Legacy lamp", new LegacyLamp());
    private final DeviceEventManager events = new DeviceEventManager();
    private final DefaultSmartHomeController controller = new DefaultSmartHomeController(
            new SmartHome("Test", List.of(light, lamp)), events);

    @Test
    @DisplayName("Duplicate Subscriptions And Unsubscribe Work")
    void duplicateSubscriptionsAndUnsubscribeWork() {
        AtomicInteger calls = new AtomicInteger();
        DeviceObserver observer = device -> calls.incrementAndGet();
        events.subscribe(observer);
        events.subscribe(observer);
        controller.turnOn("light");
        assertEquals(1, calls.get());
        events.unsubscribe(observer);
        events.unsubscribe(observer);
        controller.turnOff("light");
        assertEquals(1, calls.get());
    }

    @Test
    @DisplayName("Callback Can Unsubscribe Without Skipping Other Observers")
    void callbackCanUnsubscribeWithoutSkippingOtherObservers() {
        AtomicInteger calls = new AtomicInteger();
        DeviceObserver selfRemoving = new DeviceObserver() {
            public void onDeviceChanged(DeviceEvent event) { events.unsubscribe(this); }
        };
        events.subscribe(selfRemoving);
        events.subscribe(device -> calls.incrementAndGet());
        controller.turnOn("light");
        controller.turnOff("light");
        assertEquals(2, calls.get());
    }

    @Test
    @DisplayName("Failing Observer Does Not Prevent Delivery To Others")
    void failingObserverDoesNotPreventDeliveryToOthers() {
        AtomicInteger calls = new AtomicInteger();
        events.subscribe(device -> { throw new IllegalArgumentException("Failed subscriber"); });
        events.subscribe(device -> calls.incrementAndGet());
        assertDoesNotThrow(() -> controller.turnOn("light"));
        var failures = events.drainFailures();
        assertEquals(1, failures.size());
        assertEquals("light", failures.getFirst().event().id());
        assertInstanceOf(IllegalArgumentException.class, failures.getFirst().cause());
        assertTrue(events.drainFailures().isEmpty());
        assertEquals(1, calls.get());
        assertTrue(light.isOn());
    }

    @Test
    @DisplayName("Long Chain Of Nested Changes Does Not Use Recursive Delivery")
    void longChainOfNestedChangesDoesNotUseRecursiveDelivery() {
        int[] remaining = {2000};
        int[] delivered = {0};
        events.subscribe(event -> {
            if (remaining[0]-- > 0) {
                if (event.on()) controller.turnOff(event.id());
                else controller.turnOn(event.id());
            }
        });
        events.subscribe(event -> delivered[0]++);
        assertDoesNotThrow(() -> controller.turnOn("lamp"));
        assertEquals(2001, delivered[0]);
        assertTrue(lamp.isOn());
        assertTrue(events.drainFailures().isEmpty());
    }

    @Test
    @DisplayName("Null Observer Dependencies Are Rejected")
    void nullObserverDependenciesAreRejected() {
        assertThrows(NullPointerException.class, () -> events.subscribe(null));
        assertThrows(NullPointerException.class, () -> events.unsubscribe(null));
        assertThrows(NullPointerException.class, () -> events.notifyDeviceChanged(null));
    }

    @Test
    @DisplayName("New Subscriber Should Start Receiving Events From Next Publication")
    void newSubscriberShouldStartReceivingEventsFromNextPublication() {
        List<DeviceEvent> received = new ArrayList<>();
        DeviceObserver lateSubscriber = received::add;
        events.subscribe(event -> events.subscribe(lateSubscriber));

        controller.turnOn("light");
        assertTrue(received.isEmpty());
        controller.turnOff("light");

        assertEquals(1, received.size());
        assertFalse(received.getFirst().on());
    }
}
