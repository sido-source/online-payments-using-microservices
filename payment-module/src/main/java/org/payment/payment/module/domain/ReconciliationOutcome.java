package org.payment.payment.module.domain;

public enum ReconciliationOutcome {
    /**
     * Reconciliation confirmed the operation succeeded
     */
    CONFIRMED_SUCCESS,
    
    /**
     * Reconciliation confirmed the operation failed
     */
    CONFIRMED_FAILED,
    
    /**
     * Reconciliation found a mismatch (e.g., amount difference)
     * Requires manual review
     */
    MISMATCH,
    
    /**
     * Still pending - no information available yet
     */
    STILL_PENDING;
}
