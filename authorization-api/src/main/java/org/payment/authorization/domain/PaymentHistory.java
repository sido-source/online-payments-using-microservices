package org.payment.authorization.domain;

import java.time.Instant;
import java.util.LinkedList;
import java.util.List;

// No business logic here
// Only append-style of events using LinkedList
public class PaymentHistory {
    private final LinkedList<AuthorizationEvent> events;
    
    public PaymentHistory() {
        this.events = new LinkedList<>();
    }
    
    public void appendEvent(AuthorizationEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("Event cannot be null");
        }
        events.add(event);
    }
    
    public List<AuthorizationEvent> getEvents() {
        return List.copyOf(events);
    }
    
    public AuthorizationEvent getLastEvent() {
        return events.isEmpty() ? null : events.getLast();
    }
    
    public boolean hasEvent(AuthorizationEventType eventType) {
        return events.stream()
            .anyMatch(event -> event.eventType() == eventType);
    }
    
    public long countEvents(AuthorizationEventType eventType) {
        return events.stream()
            .filter(event -> event.eventType() == eventType)
            .count();
    }
}
