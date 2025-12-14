package org.payment.processor.adyen.orchestrator;

// Value Object - immutable
public record BillingAddress(
    String street,
    String city,
    String postalCode,
    Country country
) {
    
    public BillingAddress {
        if (street == null || street.isBlank()) {
            throw new IllegalArgumentException("Street cannot be blank");
        }
        if (city == null || city.isBlank()) {
            throw new IllegalArgumentException("City cannot be blank");
        }
        if (postalCode == null || postalCode.isBlank()) {
            throw new IllegalArgumentException("Postal code cannot be blank");
        }
        if (country == null) {
            throw new IllegalArgumentException("Country cannot be null");
        }
    }
    
    public static BillingAddress of(String street, String city, String postalCode, Country country) {
        return new BillingAddress(street, city, postalCode, country);
    }
}
