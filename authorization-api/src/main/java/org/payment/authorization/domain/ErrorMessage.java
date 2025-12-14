package org.payment.authorization.domain;

// Value Object - Error information
public record ErrorMessage(
    int code,
    String shortDescription,
    String longDescription,
    ErrorCategory category
) {
    
    public ErrorMessage {
        if (code <= 0) {
            throw new IllegalArgumentException("Error code must be positive");
        }
        if (shortDescription == null || shortDescription.isBlank()) {
            throw new IllegalArgumentException("Short description cannot be blank");
        }
        if (category == null) {
            throw new IllegalArgumentException("Error category cannot be null");
        }
    }
    
    public static ErrorMessage of(int code, String shortDescription, String longDescription, ErrorCategory category) {
        return new ErrorMessage(code, shortDescription, longDescription, category);
    }
    
    public static ErrorMessage validationError(int code, String description) {
        return new ErrorMessage(code, description, description, ErrorCategory.VALIDATION);
    }
    
    public static ErrorMessage businessError(int code, String description) {
        return new ErrorMessage(code, description, description, ErrorCategory.BUSINESS_RULE);
    }
    
    public static ErrorMessage technicalError(int code, String description) {
        return new ErrorMessage(code, description, description, ErrorCategory.TECHNICAL);
    }
    
    public boolean isRetryable() {
        return category.isRetryable();
    }
}
