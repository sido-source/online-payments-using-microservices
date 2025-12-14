package org.payment.processor.adyen.orchestrator;

import java.time.Instant;

// PSP Event - immutable
public record PspEvent(
    String pspEventId,
    String pspReference,
    PspEventType eventType,
    Instant receivedAt,
    String rawPayload
) {
    
    public PspEvent {
        if (pspEventId == null || pspEventId.isBlank()) {
            throw new IllegalArgumentException("PSP Event ID cannot be blank");
        }
        if (eventType == null) {
            throw new IllegalArgumentException("PSP Event type cannot be null");
        }
        if (receivedAt == null) {
            throw new IllegalArgumentException("Received at timestamp cannot be null");
        }
    }
    
    public static PspEvent of(String pspEventId, String pspReference, PspEventType eventType, String rawPayload) {
        return new PspEvent(pspEventId, pspReference, eventType, Instant.now(), rawPayload);
    }
}
