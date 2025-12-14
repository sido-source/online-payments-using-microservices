package org.payment;

/**
 * Level 3: Payment Envelope Status (PSP Technical Layer)
 * 
 * Audience: Developers only
 * 
 * Represents the technical PSP communication status.
 * This is the most granular status level focused on PSP interaction details.
 * 
 * Reconciliation Note:
 * - RESPONSE_NOT_RECEIVED triggers reconciliation at Level 0
 * - Can occur during authorization or capture
 * - Resolved via webhooks, notifications, or batch files
 */
public enum PaymentEnvelopeStatus {
    
    /**
     * Payment processing started internally
     * Technical: "Orchestrator initialized"
     */
    STARTED,
    
    /**
     * Request sent to PSP - waiting for response
     * Technical: "PSP API call made, awaiting response"
     * Note: This is where timeouts are monitored (e.g., 5 second threshold)
     */
    SENT,
    
    /**
     * PSP operation completed successfully
     * Technical: "PSP returned success response"
     */
    COMPLETED,
    
    /**
     * PSP operation failed
     * Technical: "PSP returned failure/decline"
     */
    FAILED,
    
    /**
     * No response received from PSP within timeout
     * Technical: "PSP response timeout - requires reconciliation"
     * 
     * Reconciliation Process:
     * 1. Level 0 moves to PENDING_RECONCILIATION
     * 2. Wait for PSP webhook/notification/batch file
     * 3. Reconcile actual status
     * 4. Update Level 0 to RECONCILED_SUCCESS or RECONCILED_FAILED
     */
    RESPONSE_NOT_RECEIVED;
    
    public boolean isTerminal() {
        return this == COMPLETED || this == FAILED;
    }
    
    public boolean needsReconciliation() {
        return this == RESPONSE_NOT_RECEIVED;
    }
}
