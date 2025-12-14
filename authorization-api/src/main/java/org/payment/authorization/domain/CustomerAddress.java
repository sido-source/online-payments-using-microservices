package org.payment.authorization.domain;

// Value Object - Customer address
public record CustomerAddress(
    String street,
    String city,
    String postalCode,
    String countryCode
) {
    
    public CustomerAddress {
        if (street == null || street.isBlank()) {
            throw new IllegalArgumentException("Street cannot be blank");
        }
        if (city == null || city.isBlank()) {
            throw new IllegalArgumentException("City cannot be blank");
        }
        if (postalCode == null || postalCode.isBlank()) {
            throw new IllegalArgumentException("Postal code cannot be blank");
        }
        if (countryCode == null || countryCode.length() != 2) {
            throw new IllegalArgumentException("Country code must be 2 characters");
        }
    }
    
    public static CustomerAddress of(String street, String city, String postalCode, String countryCode) {
        return new CustomerAddress(street, city, postalCode, countryCode);
    }
}
