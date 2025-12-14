package org.payment.authorization.domain;

import java.time.Instant;

// Domain Event - immutable
public record AuthorizationEvent(
    String eventId,
    AuthorizationEventType eventType,
    Instant occurredAt,
    String description
) {
    
    public AuthorizationEvent {
        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("Event ID cannot be blank");
        }
        if (eventType == null) {
            throw new IllegalArgumentException("Event type cannot be null");
        }
        if (occurredAt == null) {
            throw new IllegalArgumentException("Occurred at timestamp cannot be null");
        }
    }
    
    public static AuthorizationEvent of(AuthorizationEventType eventType, String description) {
        return new AuthorizationEvent(
            java.util.UUID.randomUUID().toString(),
            eventType,
            Instant.now(),
            description
        );
    }
}
