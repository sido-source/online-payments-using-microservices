package org.payment.payment.module.domain;

public record PaymentId(String value) {
    
    public PaymentId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Payment ID cannot be blank");
        }
    }
    
    public static PaymentId generate() {
        return new PaymentId("PAY-" + java.util.UUID.randomUUID().toString());
    }
    
    public static PaymentId of(String value) {
        return new PaymentId(value);
    }
}
