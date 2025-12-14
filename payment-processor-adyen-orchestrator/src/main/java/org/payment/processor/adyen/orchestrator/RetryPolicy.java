package org.payment.processor.adyen.orchestrator;

import org.payment.PaymentEnvelopeStatus;

public class RetryPolicy {
    private final int maxRetries;
    private int currentRetry;
    
    public RetryPolicy(int maxRetries) {
        if (maxRetries < 0) {
            throw new IllegalArgumentException("Max retries cannot be negative");
        }
        this.maxRetries = maxRetries;
        this.currentRetry = 0;
    }
    
    public boolean canRetry(PaymentEnvelopeStatus status, FailureReason failureReason) {
        if (currentRetry >= maxRetries) {
            return false;
        }
        
        if (status == PaymentEnvelopeStatus.COMPLETED) {
            return false;
        }
        
        if (failureReason != null && !failureReason.isRetryable()) {
            return false;
        }
        
        return status == PaymentEnvelopeStatus.FAILED || 
               status == PaymentEnvelopeStatus.RESPONSE_NOT_RECEIVED;
    }
    
    public void incrementRetry() {
        currentRetry++;
    }
    
    public int getCurrentRetry() {
        return currentRetry;
    }
    
    public int getMaxRetries() {
        return maxRetries;
    }
    
    public int getRemainingRetries() {
        return Math.max(0, maxRetries - currentRetry);
    }
    
    public void reset() {
        currentRetry = 0;
    }
}
