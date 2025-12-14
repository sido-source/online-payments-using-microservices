package org.payment.processor.adyen.orchestrator;

// Value Object - immutable
public record Country(String isoCode, String name) {
    
    public Country {
        if (isoCode == null || isoCode.length() != 2) {
            throw new IllegalArgumentException("Country ISO code must be 2 characters");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Country name cannot be blank");
        }
    }
    
    public static Country of(String isoCode, String name) {
        return new Country(isoCode, name);
    }
}
