package org.payment.payment.module.domain;

import java.time.Instant;

/**
 * Reconciliation result - immutable
 */
public record ReconciliationResult(
    ReconciliationType type,
    ReconciliationOutcome outcome,
    String originalStatus,
    String reconciledStatus,
    Instant reconciledAt,
    String description,
    boolean requiresManualReview
) {
    
    public ReconciliationResult {
        if (type == null) {
            throw new IllegalArgumentException("Reconciliation type cannot be null");
        }
        if (outcome == null) {
            throw new IllegalArgumentException("Reconciliation outcome cannot be null");
        }
        if (reconciledAt == null) {
            throw new IllegalArgumentException("Reconciled at timestamp cannot be null");
        }
    }
    
    public static ReconciliationResult success(
        ReconciliationType type, 
        String originalStatus, 
        String reconciledStatus,
        String description
    ) {
        return new ReconciliationResult(
            type,
            ReconciliationOutcome.CONFIRMED_SUCCESS,
            originalStatus,
            reconciledStatus,
            Instant.now(),
            description,
            false
        );
    }
    
    public static ReconciliationResult failed(
        ReconciliationType type,
        String originalStatus,
        String reconciledStatus,
        String description
    ) {
        return new ReconciliationResult(
            type,
            ReconciliationOutcome.CONFIRMED_FAILED,
            originalStatus,
            reconciledStatus,
            Instant.now(),
            description,
            false
        );
    }
    
    public static ReconciliationResult mismatch(
        ReconciliationType type,
        String originalStatus,
        String reconciledStatus,
        String description
    ) {
        return new ReconciliationResult(
            type,
            ReconciliationOutcome.MISMATCH,
            originalStatus,
            reconciledStatus,
            Instant.now(),
            description,
            true
        );
    }
    
    public boolean isSuccess() {
        return outcome == ReconciliationOutcome.CONFIRMED_SUCCESS;
    }
    
    public boolean isFailed() {
        return outcome == ReconciliationOutcome.CONFIRMED_FAILED;
    }
}
