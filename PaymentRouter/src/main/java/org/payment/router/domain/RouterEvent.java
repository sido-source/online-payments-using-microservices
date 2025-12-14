package org.payment.router.domain;

import java.time.Instant;

public record RouterEvent(
    String eventId,
    String routerId,
    RouterEventType eventType,
    Instant occurredAt,
    String description
) {
    
    public RouterEvent {
        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("Event ID cannot be blank");
        }
        if (routerId == null || routerId.isBlank()) {
            throw new IllegalArgumentException("Router ID cannot be blank");
        }
        if (eventType == null) {
            throw new IllegalArgumentException("Event type cannot be null");
        }
        if (occurredAt == null) {
            throw new IllegalArgumentException("Occurred at timestamp cannot be null");
        }
    }
    
    public static RouterEvent of(String routerId, RouterEventType eventType, String description) {
        return new RouterEvent(
            java.util.UUID.randomUUID().toString(),
            routerId,
            eventType,
            Instant.now(),
            description
        );
    }
}
