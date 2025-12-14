package org.payment.payment.module.domain;

import java.util.LinkedList;
import java.util.List;

public class PaymentHistory {
    private final LinkedList<PaymentEvent> events;
    
    public PaymentHistory() {
        this.events = new LinkedList<>();
    }
    
    public void appendEvent(PaymentEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("Event cannot be null");
        }
        events.add(event);
    }
    
    public List<PaymentEvent> getEvents() {
        return List.copyOf(events);
    }
    
    public PaymentEvent getLastEvent() {
        return events.isEmpty() ? null : events.getLast();
    }
    
    public long countEvents(PaymentEventType eventType) {
        return events.stream()
            .filter(event -> event.eventType() == eventType)
            .count();
    }
}
