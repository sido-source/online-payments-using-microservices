package org.payment.payment.module.domain;

import java.time.Instant;

public record PaymentEvent(
    String eventId,
    String paymentId,
    PaymentEventType eventType,
    Instant occurredAt,
    String description
) {
    
    public PaymentEvent {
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
    
    public static PaymentEvent of(String paymentId, PaymentEventType eventType, String description) {
        return new PaymentEvent(
            java.util.UUID.randomUUID().toString(),
            paymentId,
            eventType,
            Instant.now(),
            description
        );
    }
}
