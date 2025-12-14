package org.payment.processor.adyen.orchestrator;

// Value Object - immutable
public record Debitor(
    String customerId,
    String name,
    String email,
    BillingAddress billingAddress
) {
    
    public Debitor {
        if (customerId == null || customerId.isBlank()) {
            throw new IllegalArgumentException("Customer ID cannot be blank");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Debitor name cannot be blank");
        }
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("Valid email is required");
        }
    }
    
    public static Debitor of(String customerId, String name, String email, BillingAddress billingAddress) {
        return new Debitor(customerId, name, email, billingAddress);
    }
}
