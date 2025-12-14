package org.payment.processor.adyen.orchestrator;

import java.time.Instant;

// Domain Event - immutable
public record PaymentDomainEvent(
    String eventId,
    String paymentId,
    PaymentEventType eventType,
    Instant occurredAt,
    String description
) {
    
    public PaymentDomainEvent {
        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("Event ID cannot be blank");
        }
        if (paymentId == null || paymentId.isBlank()) {
            throw new IllegalArgumentException("Payment ID cannot be blank");
        }
        if (eventType == null) {
            throw new IllegalArgumentException("Event type cannot be null");
        }
        if (occurredAt == null) {
            throw new IllegalArgumentException("Occurred at timestamp cannot be null");
        }
    }
    
    public static PaymentDomainEvent of(String eventId, String paymentId, PaymentEventType eventType, String description) {
        return new PaymentDomainEvent(eventId, paymentId, eventType, Instant.now(), description);
    }
}
