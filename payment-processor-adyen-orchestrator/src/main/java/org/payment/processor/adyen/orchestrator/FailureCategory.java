package org.payment.processor.adyen.orchestrator;

public enum FailureCategory {
    NETWORK_ERROR(true),
    TIMEOUT(true),
    INSUFFICIENT_FUNDS(false),
    INVALID_CARD(false),
    FRAUD_DETECTED(false),
    EXPIRED_CARD(false),
    DECLINED_BY_ISSUER(false),
    PSP_ERROR(true),
    VALIDATION_ERROR(false),
    TECHNICAL_ERROR(true);
    
    private final boolean retryable;
    
    FailureCategory(boolean retryable) {
        this.retryable = retryable;
    }
    
    public boolean isRetryable() {
        return retryable;
    }
}
