package org.payment.payment.module.domain;

/**
 * Business-level payment status
 * Audience: Business users, Operations, Customer Support
 * 
 * These statuses represent the overall payment journey from a business perspective,
 * hiding technical complexity of PSP interactions.
 */
public enum PaymentStatus {
    
    /**
     * Payment has been created but not yet processed
     * Business: "We received the payment request"
     */
    PENDING,
    
    /**
     * Payment is being processed through our systems
     * Business: "We are processing your payment"
     */
    PROCESSING,
    
    /**
     * Authorization successful - money is reserved
     * Business: "Payment authorized - funds reserved"
     * Note: Money blocked but not yet captured
     */
    AUTHORIZED,
    
    /**
     * Payment fully completed - money captured
     * Business: "Payment successful - transaction complete"
     */
    COMPLETED,
    
    /**
     * Payment failed - no retry possible
     * Business: "Payment failed - please try again or use different payment method"
     */
    FAILED,
    
    /**
     * Payment cancelled by customer or system
     * Business: "Payment cancelled"
     */
    CANCELLED,
    
    /**
     * Payment refunded (full or partial)
     * Business: "Payment refunded"
     */
    REFUNDED,
    
    /**
     * Payment partially refunded
     * Business: "Payment partially refunded"
     */
    PARTIALLY_REFUNDED,
    
    /**
     * Payment needs reconciliation - status unclear
     * Business: "We are verifying your payment status"
     * Note: Triggered when we don't get timely response from PSP
     */
    PENDING_RECONCILIATION,
    
    /**
     * Payment reconciled after uncertainty
     * Business: "Payment verified and confirmed"
     */
    RECONCILED_SUCCESS,
    
    /**
     * Payment reconciled - determined to be failed
     * Business: "Payment verification complete - payment did not succeed"
     */
    RECONCILED_FAILED,
    
    /**
     * Dispute/chargeback initiated
     * Business: "Payment disputed by customer"
     */
    DISPUTED,
    
    /**
     * Payment expired (authorization not captured in time)
     * Business: "Payment authorization expired - please retry"
     */
    EXPIRED;
    
    public boolean isTerminal() {
        return this == COMPLETED || 
               this == FAILED || 
               this == CANCELLED || 
               this == REFUNDED ||
               this == RECONCILED_FAILED ||
               this == EXPIRED;
    }
    
    public boolean isSuccessful() {
        return this == COMPLETED || 
               this == AUTHORIZED ||
               this == RECONCILED_SUCCESS;
    }
    
    public boolean needsReconciliation() {
        return this == PENDING_RECONCILIATION;
    }
    
    public boolean canBeCaptured() {
        return this == AUTHORIZED;
    }
    
    public boolean canBeRefunded() {
        return this == COMPLETED || 
               this == PARTIALLY_REFUNDED;
    }
    
    public boolean canBeCancelled() {
        return this == PENDING || 
               this == PROCESSING || 
               this == AUTHORIZED;
    }
}
