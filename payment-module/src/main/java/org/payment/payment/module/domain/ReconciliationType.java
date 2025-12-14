package org.payment.payment.module.domain;

/**
 * Reconciliation types in the payment lifecycle
 */
public enum ReconciliationType {
    
    /**
     * Authorization reconciliation
     * Occurs when: We don't get authorization response within timeout (e.g., 5 seconds)
     * Resolution: Wait for webhook/notification/batch file to reconcile
     */
    AUTHORIZATION,
    
    /**
     * Capture reconciliation  
     * Occurs when: Capture request times out or response unclear
     * Resolution: Verify with PSP if capture succeeded
     */
    CAPTURE,
    
    /**
     * Refund reconciliation
     * Occurs when: Refund request times out or response unclear
     * Resolution: Verify refund status with PSP
     */
    REFUND,
    
    /**
     * Amount reconciliation
     * Occurs when: PSP captured amount differs from requested amount
     * Resolution: Record discrepancy, notify operations
     */
    AMOUNT_MISMATCH;
}
