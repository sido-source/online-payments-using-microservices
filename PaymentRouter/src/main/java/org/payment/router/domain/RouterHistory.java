package org.payment.router.domain;

import java.util.LinkedList;
import java.util.List;

public class RouterHistory {
    private final LinkedList<RouterEvent> events;
    
    public RouterHistory() {
        this.events = new LinkedList<>();
    }
    
    public void appendEvent(RouterEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("Event cannot be null");
        }
        events.add(event);
    }
    
    public List<RouterEvent> getEvents() {
        return List.copyOf(events);
    }
    
    public RouterEvent getLastEvent() {
        return events.isEmpty() ? null : events.getLast();
    }
}
