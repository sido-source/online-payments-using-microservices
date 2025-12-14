package org.payment.payment.module.domain;

public record OrderReference(String value) {
    
    public OrderReference {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Order reference cannot be blank");
        }
    }
    
    public static OrderReference of(String value) {
        return new OrderReference(value);
    }
}
