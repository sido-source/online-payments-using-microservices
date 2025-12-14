package org.payment.processor.adyen.orchestrator;

// Value Object - immutable
public record FailureReason(
    String code,
    String message,
    FailureCategory category
) {
    
    public FailureReason {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Failure code cannot be blank");
        }
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Failure message cannot be blank");
        }
        if (category == null) {
            throw new IllegalArgumentException("Failure category cannot be null");
        }
    }
    
    public static FailureReason of(String code, String message, FailureCategory category) {
        return new FailureReason(code, message, category);
    }
    
    public boolean isRetryable() {
        return category.isRetryable();
    }
}
