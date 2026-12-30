package com.mikeharris.pizzabuilder;

import java.util.List;

import org.springframework.stereotype.Service;

// SERVICE LAYER: turns the saved events into the funnel's numbers.
@Service
public class FunnelService {

    private final EventStore events;

    public FunnelService(EventStore events) {
        this.events = events;
    }

    public Funnel current() {
        return new Funnel(
                events.count(EventStore.SIGNED_UP),
                events.count(EventStore.FIRST_CALL),
                events.count(EventStore.FIRST_QUOTE),
                events.count(EventStore.FIRST_ORDER),
                median(events.secondsBetween(EventStore.SIGNED_UP, EventStore.FIRST_CALL)),
                new CallSources(
                        events.countAllSources(),
                        events.countSource(EventStore.BUTTON),
                        events.countSource(EventStore.OWN_CODE),
                        events.countSource(EventStore.AI_AGENT)),
                events.countOrderErrors());
    }

    // The middle value. We use it instead of the average because one developer who comes back
    // two days later would make the average look terrible for everyone.
    static Double median(List<Double> values) {
        if (values.isEmpty()) {
            return null;
        }
        List<Double> sorted = values.stream().sorted().toList();
        int middle = sorted.size() / 2;
        if (sorted.size() % 2 == 1) {
            return sorted.get(middle);
        }
        // An even number of values has two in the middle, so take the point halfway between them.
        return (sorted.get(middle - 1) + sorted.get(middle)) / 2;
    }
}
