package org.payment.authorization.domain;

import org.payment.AuthorizationStatus;
import java.time.Instant;

// Aggregate Root - Authorization business logic
public class AuthorizationAggregateRoot {
    
    private final RequestId requestId;
    private AuthorizationStatus authorizationStatus;
    private final Customer customer;
    private final PaymentMethod paymentMethod;
    private final Amount amount;
    private final PaymentHistory history;
    private ErrorMessage errorMessage;
    private Instant createdAt;
    private Instant lastModifiedAt;
    
    // Constructor - creates new authorization request
    public AuthorizationAggregateRoot(
        Customer customer,
        PaymentMethod paymentMethod,
        Amount amount
    ) {
        if (customer == null) {
            throw new IllegalArgumentException("Customer cannot be null");
        }
        if (paymentMethod == null) {
            throw new IllegalArgumentException("Payment method cannot be null");
        }
        if (amount == null) {
            throw new IllegalArgumentException("Amount cannot be null");
        }
        
        this.requestId = RequestId.generate();
        this.customer = customer;
        this.paymentMethod = paymentMethod;
        this.amount = amount;
        this.history = new PaymentHistory();
        this.authorizationStatus = AuthorizationStatus.STARTED;
        this.createdAt = Instant.now();
        this.lastModifiedAt = Instant.now();
        
        recordEvent(AuthorizationEventType.AUTHORIZATION_REQUESTED, "Authorization request created");
    }
    
    // Domain behavior - validate authorization request
    public void validate() {
        if (authorizationStatus != AuthorizationStatus.STARTED) {
            throw new IllegalStateException("Cannot validate - authorization already processed");
        }
        
        recordEvent(AuthorizationEventType.VALIDATION_STARTED, "Starting validation");
        
        // Business validation logic would go here
        // For now, we just record the event
        
        recordEvent(AuthorizationEventType.VALIDATION_SUCCEEDED, "Validation completed successfully");
        this.lastModifiedAt = Instant.now();
    }
    
    // Domain behavior - route to PSP
    public void routeToPsp() {
        if (authorizationStatus != AuthorizationStatus.STARTED) {
            throw new IllegalStateException("Cannot route - authorization in invalid state: " + authorizationStatus);
        }
        
        this.authorizationStatus = AuthorizationStatus.SENT;
        this.lastModifiedAt = Instant.now();
        
        recordEvent(AuthorizationEventType.ROUTED_TO_PSP, "Authorization request routed to PSP processor");
    }
    
    // Domain behavior - mark money as blocked
    public void markMoneyBlocked() {
        if (authorizationStatus != AuthorizationStatus.SENT) {
            throw new IllegalStateException("Cannot block money - must be in SENT state");
        }
        
        this.authorizationStatus = AuthorizationStatus.MONEY_BLOCKED;
        this.lastModifiedAt = Instant.now();
        
        recordEvent(AuthorizationEventType.MONEY_BLOCKED, 
            String.format("Money blocked successfully - %s", amount.formatted()));
    }
    
    // Domain behavior - mark authorization as succeeded
    public void markAuthorizationSucceeded() {
        if (authorizationStatus == AuthorizationStatus.AUTHORIZATION_FAILED) {
            throw new IllegalStateException("Cannot succeed - authorization already failed");
        }
        
        this.authorizationStatus = AuthorizationStatus.MONEY_BLOCKED;
        this.lastModifiedAt = Instant.now();
        
        recordEvent(AuthorizationEventType.AUTHORIZATION_SUCCEEDED, "Authorization completed successfully");
    }
    
    // Domain behavior - mark authorization as failed
    public void fail(ErrorMessage error) {
        if (error == null) {
            throw new IllegalArgumentException("Error message cannot be null");
        }
        
        if (authorizationStatus == AuthorizationStatus.MONEY_BLOCKED) {
            throw new IllegalStateException("Cannot fail - money already blocked");
        }
        
        this.authorizationStatus = AuthorizationStatus.AUTHORIZATION_FAILED;
        this.errorMessage = error;
        this.lastModifiedAt = Instant.now();
        
        recordEvent(AuthorizationEventType.AUTHORIZATION_FAILED, 
            String.format("Authorization failed - %s: %s", error.code(), error.shortDescription()));
    }
    
    // Domain behavior - cancel authorization
    public void cancel() {
        if (authorizationStatus == AuthorizationStatus.MONEY_BLOCKED) {
            throw new IllegalStateException("Cannot cancel - money already blocked. Use refund instead.");
        }
        if (authorizationStatus == AuthorizationStatus.AUTHORIZATION_FAILED) {
            throw new IllegalStateException("Cannot cancel - authorization already failed");
        }
        
        this.authorizationStatus = AuthorizationStatus.AUTHORIZATION_FAILED;
        this.lastModifiedAt = Instant.now();
        
        recordEvent(AuthorizationEventType.AUTHORIZATION_CANCELLED, "Authorization cancelled by user");
    }
    
    // Record domain event
    private void recordEvent(AuthorizationEventType eventType, String description) {
        AuthorizationEvent event = AuthorizationEvent.of(eventType, description);
        history.appendEvent(event);
    }
    
    // Query methods - check state
    public boolean isStarted() {
        return authorizationStatus == AuthorizationStatus.STARTED;
    }
    
    public boolean isSent() {
        return authorizationStatus == AuthorizationStatus.SENT;
    }
    
    public boolean isMoneyBlocked() {
        return authorizationStatus == AuthorizationStatus.MONEY_BLOCKED;
    }
    
    public boolean isFailed() {
        return authorizationStatus == AuthorizationStatus.AUTHORIZATION_FAILED;
    }
    
    public boolean hasError() {
        return errorMessage != null;
    }
    
    public boolean canRetry() {
        return isFailed() && errorMessage != null && errorMessage.isRetryable();
    }
    
    // Getters
    public RequestId getRequestId() {
        return requestId;
    }
    
    public AuthorizationStatus getAuthorizationStatus() {
        return authorizationStatus;
    }
    
    public Customer getCustomer() {
        return customer;
    }
    
    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }
    
    public Amount getAmount() {
        return amount;
    }
    
    public PaymentHistory getHistory() {
        return history;
    }
    
    public ErrorMessage getErrorMessage() {
        return errorMessage;
    }
    
    public Instant getCreatedAt() {
        return createdAt;
    }
    
    public Instant getLastModifiedAt() {
        return lastModifiedAt;
    }
}
