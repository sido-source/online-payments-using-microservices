package org.payment.authorization.domain;

// Value Object - Unique identifier for authorization request
public record RequestId(String value) {
    
    public RequestId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Request ID cannot be blank");
        }
        if (value.length() > 50) {
            throw new IllegalArgumentException("Request ID too long");
        }
    }
    
    public static RequestId generate() {
        return new RequestId(java.util.UUID.randomUUID().toString());
    }
    
    public static RequestId of(String value) {
        return new RequestId(value);
    }
}
