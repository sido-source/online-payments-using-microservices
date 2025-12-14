package org.payment.authorization.domain;

public enum ErrorCategory {
    VALIDATION(false),
    BUSINESS_RULE(false),
    TECHNICAL(true),
    NETWORK(true),
    TIMEOUT(true),
    PSP_ERROR(true);
    
    private final boolean retryable;
    
    ErrorCategory(boolean retryable) {
        this.retryable = retryable;
    }
    
    public boolean isRetryable() {
        return retryable;
    }
}
