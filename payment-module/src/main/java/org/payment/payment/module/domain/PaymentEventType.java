package org.payment.payment.module.domain;

public enum PaymentEventType {
    // Lifecycle events
    PAYMENT_CREATED,
    
    // Authorization events
    AUTHORIZATION_STARTED,
    AUTHORIZATION_SUCCEEDED,
    AUTHORIZATION_FAILED,
    
    // Capture events
    CAPTURE_STARTED,
    CAPTURE_SUCCEEDED,
    CAPTURE_FAILED,
    
    // Refund events
    REFUND_STARTED,
    REFUND_SUCCEEDED,
    REFUND_FAILED,
    
    // Reconciliation events
    RECONCILIATION_REQUIRED,
    RECONCILIATION_COMPLETED,
    RECONCILIATION_MISMATCH,
    
    // Other events
    PAYMENT_CANCELLED,
    PAYMENT_EXPIRED,
    AMOUNT_MISMATCH,
    DISPUTE_RAISED
}
