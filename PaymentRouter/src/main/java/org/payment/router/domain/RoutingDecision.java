package org.payment.router.domain;

import java.time.Instant;

/**
 * Routing decision record - immutable
 */
public record RoutingDecision(
    String processorCode,
    String reason,
    RoutingContext context,
    Instant decidedAt
) {
    
    public RoutingDecision {
        if (processorCode == null || processorCode.isBlank()) {
            throw new IllegalArgumentException("Processor code cannot be blank");
        }
        if (context == null) {
            throw new IllegalArgumentException("Routing context cannot be null");
        }
        if (decidedAt == null) {
            throw new IllegalArgumentException("Decided at timestamp cannot be null");
        }
    }
    
    public static RoutingDecision of(String processorCode, String reason, RoutingContext context) {
        return new RoutingDecision(processorCode, reason, context, Instant.now());
    }
}
