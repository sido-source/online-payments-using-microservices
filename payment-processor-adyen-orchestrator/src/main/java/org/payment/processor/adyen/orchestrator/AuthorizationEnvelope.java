package org.payment.processor.adyen.orchestrator;

import org.payment.PaymentEnvelopeStatus;
import java.time.Instant;
import java.util.UUID;

// Aggregate Root - maintains domain invariants
public class AuthorizationEnvelope {
    
    private final String paymentId;
    private final RequestId requestId;
    private PaymentEnvelopeStatus status;
    private final PaymentContext context;
    private final RetryPolicy retryPolicy;
    private PaymentHistory history;
    private Reconciliation reconciliation;
    private FailureReason lastFailureReason;
    private Instant createdAt;
    private Instant lastModifiedAt;
    
    public AuthorizationEnvelope(PaymentContext context, RetryPolicy retryPolicy) {
        if (context == null) {
            throw new IllegalArgumentException("Payment context cannot be null");
        }
        if (retryPolicy == null) {
            throw new IllegalArgumentException("Retry policy cannot be null");
        }
        
        this.paymentId = UUID.randomUUID().toString();
        this.context = context;
        this.retryPolicy = retryPolicy;
        this.history = new PaymentHistory();
        this.status = PaymentEnvelopeStatus.STARTED;
        this.createdAt = Instant.now();
        this.lastModifiedAt = Instant.now();
        
        recordDomainEvent(PaymentEventType.PAYMENT_INITIATED, "Payment envelope created");
    }
    
    // Domain invariants enforced here
    public void authorize() {
        validateStateTransition(PaymentEnvelopeStatus.SENT);
        
        this.status = PaymentEnvelopeStatus.SENT;
        this.lastModifiedAt = Instant.now();
        
        recordDomainEvent(PaymentEventType.AUTHORIZATION_REQUESTED, "Authorization request sent to PSP");
    }
    
    public void markAuthorizationSucceeded() {
        validateStateTransition(PaymentEnvelopeStatus.COMPLETED);
        
        this.status = PaymentEnvelopeStatus.COMPLETED;
        this.lastModifiedAt = Instant.now();
        
        recordDomainEvent(PaymentEventType.AUTHORIZATION_SUCCEEDED, "Authorization completed successfully");
    }
    
    public void capture() {
        if (status != PaymentEnvelopeStatus.COMPLETED) {
            throw new IllegalStateException("Cannot capture - payment must be authorized first");
        }
        
        this.status = PaymentEnvelopeStatus.SENT;
        this.lastModifiedAt = Instant.now();
        
        recordDomainEvent(PaymentEventType.CAPTURE_REQUESTED, "Capture request sent to PSP");
    }
    
    public void markCaptureSucceeded() {
        validateStateTransition(PaymentEnvelopeStatus.COMPLETED);
        
        this.status = PaymentEnvelopeStatus.COMPLETED;
        this.lastModifiedAt = Instant.now();
        
        recordDomainEvent(PaymentEventType.CAPTURE_SUCCEEDED, "Capture completed successfully");
    }
    
    public void fail(FailureReason reason) {
        if (reason == null) {
            throw new IllegalArgumentException("Failure reason cannot be null");
        }
        
        this.lastFailureReason = reason;
        this.lastModifiedAt = Instant.now();
        
        if (retryPolicy.canRetry(status, reason)) {
            retryPolicy.incrementRetry();
            recordDomainEvent(PaymentEventType.RETRY_ATTEMPTED, 
                String.format("Retry %d/%d - Reason: %s", 
                    retryPolicy.getCurrentRetry(), 
                    retryPolicy.getMaxRetries(), 
                    reason.message()));
        } else {
            this.status = PaymentEnvelopeStatus.FAILED;
            String failureMessage = String.format("Payment failed permanently - %s: %s", 
                reason.code(), reason.message());
            
            if (reason.category() == FailureCategory.NETWORK_ERROR || 
                reason.category() == FailureCategory.TIMEOUT) {
                this.status = PaymentEnvelopeStatus.RESPONSE_NOT_RECEIVED;
                recordDomainEvent(PaymentEventType.AUTHORIZATION_FAILED, 
                    "Response not received from PSP");
            } else {
                recordDomainEvent(PaymentEventType.AUTHORIZATION_FAILED, failureMessage);
            }
        }
    }
    
    public void cancel() {
        if (status == PaymentEnvelopeStatus.COMPLETED) {
            throw new IllegalStateException("Cannot cancel a completed payment");
        }
        if (status == PaymentEnvelopeStatus.FAILED) {
            throw new IllegalStateException("Cannot cancel a failed payment");
        }
        
        this.status = PaymentEnvelopeStatus.FAILED;
        this.lastModifiedAt = Instant.now();
        
        recordDomainEvent(PaymentEventType.PAYMENT_CANCELLED, "Payment cancelled by user");
    }
    
    public void attachReconciliation(Reconciliation reconciliation) {
        if (reconciliation == null) {
            throw new IllegalArgumentException("Reconciliation cannot be null");
        }
        
        this.reconciliation = reconciliation;
        this.lastModifiedAt = Instant.now();
        
        recordDomainEvent(PaymentEventType.RECONCILIATION_COMPLETED, 
            String.format("Reconciliation completed - Match: %s", reconciliation.isReconciled()));
    }
    
    public void recordPspEvent(PspEvent pspEvent) {
        if (pspEvent == null) {
            throw new IllegalArgumentException("PSP event cannot be null");
        }
        
        history.appendPspEvent(pspEvent);
        this.lastModifiedAt = Instant.now();
    }
    
    private void recordDomainEvent(PaymentEventType eventType, String description) {
        PaymentDomainEvent event = PaymentDomainEvent.of(
            UUID.randomUUID().toString(),
            this.paymentId,
            eventType,
            description
        );
        history.appendDomainEvent(event);
    }
    
    private void validateStateTransition(PaymentEnvelopeStatus newStatus) {
        if (status == PaymentEnvelopeStatus.FAILED) {
            throw new IllegalStateException("Cannot transition from FAILED state");
        }
        if (status == PaymentEnvelopeStatus.COMPLETED && newStatus != PaymentEnvelopeStatus.SENT) {
            throw new IllegalStateException("Cannot transition from COMPLETED state except for capture");
        }
    }
    
    // Getters
    public String getPaymentId() {
        return paymentId;
    }
    
    public PaymentEnvelopeStatus getStatus() {
        return status;
    }
    
    public PaymentContext getContext() {
        return context;
    }
    
    public RetryPolicy getRetryPolicy() {
        return retryPolicy;
    }
    
    public PaymentHistory getHistory() {
        return history;
    }
    
    public Reconciliation getReconciliation() {
        return reconciliation;
    }
    
    public FailureReason getLastFailureReason() {
        return lastFailureReason;
    }
    
    public Instant getCreatedAt() {
        return createdAt;
    }
    
    public Instant getLastModifiedAt() {
        return lastModifiedAt;
    }
    
    public boolean canRetry() {
        return retryPolicy.canRetry(status, lastFailureReason);
    }
    
    public boolean isCompleted() {
        return status == PaymentEnvelopeStatus.COMPLETED;
    }
    
    public boolean isFailed() {
        return status == PaymentEnvelopeStatus.FAILED;
    }
}
