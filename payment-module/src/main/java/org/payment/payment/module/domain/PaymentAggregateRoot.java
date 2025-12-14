package org.payment.payment.module.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Level 0: Payment Aggregate Root
 * 
 * Audience: Business users, Operations, Customer Support, Developers
 * 
 * This is the top-level aggregate representing the entire payment lifecycle.
 * It orchestrates multiple sub-operations (authorization, capture, refund) and
 * maintains the overall business status.
 * 
 * Key Responsibilities:
 * - Track overall payment status (business view)
 * - Manage multiple payment operations (auth, capture, refund)
 * - Handle reconciliation scenarios
 * - Maintain payment history
 * - Provide business-friendly status
 */
public class PaymentAggregateRoot {
    
    // Identifiers
    private final PaymentId paymentId;
    private final OrderReference orderReference;
    
    // Overall status
    private PaymentStatus status;
    
    // Context - immutable payment details
    private final PaymentContext context;
    
    // Sub-aggregates (can be multiple for split payments)
    private AuthorizationSubAggregate authorization;
    private CaptureSubAggregate capture;
    private final List<RefundSubAggregate> refunds;
    
    // Reconciliation
    private final List<ReconciliationResult> reconciliations;
    private boolean pendingReconciliation;
    
    // Amounts tracking
    private BigDecimal authorizedAmount;
    private BigDecimal capturedAmount;
    private BigDecimal refundedAmount;
    
    // Timestamps
    private final Instant createdAt;
    private Instant lastModifiedAt;
    private Instant completedAt;
    
    // History
    private final PaymentHistory history;
    
    public PaymentAggregateRoot(PaymentContext context, OrderReference orderReference) {
        if (context == null) {
            throw new IllegalArgumentException("Payment context cannot be null");
        }
        if (orderReference == null) {
            throw new IllegalArgumentException("Order reference cannot be null");
        }
        
        this.paymentId = PaymentId.generate();
        this.context = context;
        this.orderReference = orderReference;
        this.status = PaymentStatus.PENDING;
        this.refunds = new ArrayList<>();
        this.reconciliations = new ArrayList<>();
        this.pendingReconciliation = false;
        this.history = new PaymentHistory();
        this.createdAt = Instant.now();
        this.lastModifiedAt = Instant.now();
        
        recordEvent(PaymentEventType.PAYMENT_CREATED, "Payment created");
    }
    
    // ========== Authorization Phase ==========
    
    public void startAuthorization() {
        if (status != PaymentStatus.PENDING) {
            throw new IllegalStateException("Cannot start authorization - payment not in PENDING state");
        }
        
        this.status = PaymentStatus.PROCESSING;
        this.lastModifiedAt = Instant.now();
        
        recordEvent(PaymentEventType.AUTHORIZATION_STARTED, "Authorization process started");
    }
    
    public void markAuthorizationSucceeded(BigDecimal authorizedAmount) {
        if (authorizedAmount == null || authorizedAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Authorized amount must be positive");
        }
        
        this.status = PaymentStatus.AUTHORIZED;
        this.authorizedAmount = authorizedAmount;
        this.lastModifiedAt = Instant.now();
        
        recordEvent(PaymentEventType.AUTHORIZATION_SUCCEEDED, 
            String.format("Authorization succeeded - Amount: %s", authorizedAmount));
    }
    
    public void markAuthorizationFailed(String reason) {
        this.status = PaymentStatus.FAILED;
        this.lastModifiedAt = Instant.now();
        
        recordEvent(PaymentEventType.AUTHORIZATION_FAILED, 
            String.format("Authorization failed - Reason: %s", reason));
    }
    
    public void markAuthorizationPendingReconciliation() {
        this.status = PaymentStatus.PENDING_RECONCILIATION;
        this.pendingReconciliation = true;
        this.lastModifiedAt = Instant.now();
        
        recordEvent(PaymentEventType.RECONCILIATION_REQUIRED, 
            "Authorization response not received within timeout - pending reconciliation");
    }
    
    public void reconcileAuthorization(ReconciliationResult result) {
        if (!pendingReconciliation) {
            throw new IllegalStateException("No pending reconciliation");
        }
        
        this.reconciliations.add(result);
        this.pendingReconciliation = false;
        this.lastModifiedAt = Instant.now();
        
        if (result.isSuccess()) {
            this.status = PaymentStatus.RECONCILED_SUCCESS;
            this.authorizedAmount = context.amount();
            recordEvent(PaymentEventType.RECONCILIATION_COMPLETED, 
                "Reconciliation complete - Authorization succeeded");
        } else if (result.isFailed()) {
            this.status = PaymentStatus.RECONCILED_FAILED;
            recordEvent(PaymentEventType.RECONCILIATION_COMPLETED, 
                "Reconciliation complete - Authorization failed");
        } else {
            // Mismatch - requires manual review
            recordEvent(PaymentEventType.RECONCILIATION_MISMATCH, 
                "Reconciliation mismatch - manual review required");
        }
    }
    
    // ========== Capture Phase ==========
    
    public void startCapture() {
        if (status != PaymentStatus.AUTHORIZED && status != PaymentStatus.RECONCILED_SUCCESS) {
            throw new IllegalStateException("Cannot capture - payment not authorized");
        }
        
        this.status = PaymentStatus.PROCESSING;
        this.lastModifiedAt = Instant.now();
        
        recordEvent(PaymentEventType.CAPTURE_STARTED, "Capture process started");
    }
    
    public void markCaptureSucceeded(BigDecimal capturedAmount) {
        if (capturedAmount == null || capturedAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Captured amount must be positive");
        }
        
        this.status = PaymentStatus.COMPLETED;
        this.capturedAmount = capturedAmount;
        this.completedAt = Instant.now();
        this.lastModifiedAt = Instant.now();
        
        // Check for amount mismatch
        if (authorizedAmount != null && !authorizedAmount.equals(capturedAmount)) {
            ReconciliationResult mismatch = ReconciliationResult.mismatch(
                ReconciliationType.AMOUNT_MISMATCH,
                authorizedAmount.toString(),
                capturedAmount.toString(),
                "Captured amount differs from authorized amount"
            );
            reconciliations.add(mismatch);
            recordEvent(PaymentEventType.AMOUNT_MISMATCH, 
                String.format("Amount mismatch - Authorized: %s, Captured: %s", 
                    authorizedAmount, capturedAmount));
        }
        
        recordEvent(PaymentEventType.CAPTURE_SUCCEEDED, 
            String.format("Capture succeeded - Amount: %s", capturedAmount));
    }
    
    public void markCaptureFailed(String reason) {
        this.status = PaymentStatus.AUTHORIZED; // Revert to authorized
        this.lastModifiedAt = Instant.now();
        
        recordEvent(PaymentEventType.CAPTURE_FAILED, 
            String.format("Capture failed - Reason: %s", reason));
    }
    
    public void markCapturePendingReconciliation() {
        this.status = PaymentStatus.PENDING_RECONCILIATION;
        this.pendingReconciliation = true;
        this.lastModifiedAt = Instant.now();
        
        recordEvent(PaymentEventType.RECONCILIATION_REQUIRED, 
            "Capture response not received within timeout - pending reconciliation");
    }
    
    public void reconcileCapture(ReconciliationResult result) {
        if (!pendingReconciliation) {
            throw new IllegalStateException("No pending reconciliation");
        }
        
        this.reconciliations.add(result);
        this.pendingReconciliation = false;
        this.lastModifiedAt = Instant.now();
        
        if (result.isSuccess()) {
            this.status = PaymentStatus.COMPLETED;
            this.capturedAmount = authorizedAmount; // Use authorized amount
            this.completedAt = Instant.now();
            recordEvent(PaymentEventType.RECONCILIATION_COMPLETED, 
                "Reconciliation complete - Capture succeeded");
        } else if (result.isFailed()) {
            this.status = PaymentStatus.AUTHORIZED; // Revert to authorized
            recordEvent(PaymentEventType.RECONCILIATION_COMPLETED, 
                "Reconciliation complete - Capture failed");
        }
    }
    
    // ========== Cancellation ==========
    
    public void cancel(String reason) {
        if (!status.canBeCancelled()) {
            throw new IllegalStateException("Cannot cancel payment in current state: " + status);
        }
        
        this.status = PaymentStatus.CANCELLED;
        this.lastModifiedAt = Instant.now();
        
        recordEvent(PaymentEventType.PAYMENT_CANCELLED, 
            String.format("Payment cancelled - Reason: %s", reason));
    }
    
    // ========== Refund Phase ==========
    
    public void startRefund(BigDecimal refundAmount) {
        if (!status.canBeRefunded()) {
            throw new IllegalStateException("Cannot refund payment in current state: " + status);
        }
        
        if (refundAmount.compareTo(capturedAmount.subtract(refundedAmount != null ? refundedAmount : BigDecimal.ZERO)) > 0) {
            throw new IllegalArgumentException("Refund amount exceeds available amount");
        }
        
        this.lastModifiedAt = Instant.now();
        
        recordEvent(PaymentEventType.REFUND_STARTED, 
            String.format("Refund started - Amount: %s", refundAmount));
    }
    
    public void markRefundSucceeded(BigDecimal refundAmount) {
        BigDecimal totalRefunded = refundedAmount != null ? refundedAmount : BigDecimal.ZERO;
        this.refundedAmount = totalRefunded.add(refundAmount);
        
        if (this.refundedAmount.compareTo(capturedAmount) >= 0) {
            this.status = PaymentStatus.REFUNDED;
        } else {
            this.status = PaymentStatus.PARTIALLY_REFUNDED;
        }
        
        this.lastModifiedAt = Instant.now();
        
        recordEvent(PaymentEventType.REFUND_SUCCEEDED, 
            String.format("Refund succeeded - Amount: %s, Total refunded: %s", 
                refundAmount, this.refundedAmount));
    }
    
    // ========== Expiration ==========
    
    public void markExpired() {
        if (status != PaymentStatus.AUTHORIZED) {
            throw new IllegalStateException("Only authorized payments can expire");
        }
        
        this.status = PaymentStatus.EXPIRED;
        this.lastModifiedAt = Instant.now();
        
        recordEvent(PaymentEventType.PAYMENT_EXPIRED, 
            "Payment authorization expired - not captured in time");
    }
    
    // ========== Query Methods ==========
    
    public boolean isPending() {
        return status == PaymentStatus.PENDING;
    }
    
    public boolean isProcessing() {
        return status == PaymentStatus.PROCESSING;
    }
    
    public boolean isAuthorized() {
        return status == PaymentStatus.AUTHORIZED;
    }
    
    public boolean isCompleted() {
        return status == PaymentStatus.COMPLETED;
    }
    
    public boolean isFailed() {
        return status == PaymentStatus.FAILED;
    }
    
    public boolean needsReconciliation() {
        return pendingReconciliation;
    }
    
    public boolean hasAmountMismatch() {
        return reconciliations.stream()
            .anyMatch(r -> r.type() == ReconciliationType.AMOUNT_MISMATCH);
    }
    
    // ========== Helper Methods ==========
    
    private void recordEvent(PaymentEventType eventType, String description) {
        PaymentEvent event = PaymentEvent.of(paymentId.value(), eventType, description);
        history.appendEvent(event);
    }
    
    // ========== Getters ==========
    
    public PaymentId getPaymentId() {
        return paymentId;
    }
    
    public OrderReference getOrderReference() {
        return orderReference;
    }
    
    public PaymentStatus getStatus() {
        return status;
    }
    
    public PaymentContext getContext() {
        return context;
    }
    
    public BigDecimal getAuthorizedAmount() {
        return authorizedAmount;
    }
    
    public BigDecimal getCapturedAmount() {
        return capturedAmount;
    }
    
    public BigDecimal getRefundedAmount() {
        return refundedAmount;
    }
    
    public List<ReconciliationResult> getReconciliations() {
        return List.copyOf(reconciliations);
    }
    
    public PaymentHistory getHistory() {
        return history;
    }
    
    public Instant getCreatedAt() {
        return createdAt;
    }
    
    public Instant getLastModifiedAt() {
        return lastModifiedAt;
    }
    
    public Instant getCompletedAt() {
        return completedAt;
    }
}
