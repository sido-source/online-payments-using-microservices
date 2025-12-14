package org.payment.authorization.domain;

// Value Object - Customer information
public record Customer(
    String customerId,
    String firstName,
    String lastName,
    String email,
    CustomerAddress address
) {
    
    public Customer {
        if (customerId == null || customerId.isBlank()) {
            throw new IllegalArgumentException("Customer ID cannot be blank");
        }
        if (firstName == null || firstName.isBlank()) {
            throw new IllegalArgumentException("First name cannot be blank");
        }
        if (lastName == null || lastName.isBlank()) {
            throw new IllegalArgumentException("Last name cannot be blank");
        }
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("Valid email is required");
        }
        if (address == null) {
            throw new IllegalArgumentException("Address cannot be null");
        }
    }
    
    public static Customer of(String customerId, String firstName, String lastName, String email, CustomerAddress address) {
        return new Customer(customerId, firstName, lastName, email, address);
    }
    
    public String fullName() {
        return firstName + " " + lastName;
    }
}
