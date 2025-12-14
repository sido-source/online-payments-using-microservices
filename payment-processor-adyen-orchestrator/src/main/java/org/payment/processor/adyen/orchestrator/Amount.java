package org.payment.processor.adyen.orchestrator;

import java.math.BigDecimal;
import java.util.Currency;

// Value Object - immutable
public record Amount(BigDecimal value, Currency currency) {
    
    public Amount {
        if (value == null) {
            throw new IllegalArgumentException("Amount value cannot be null");
        }
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Amount cannot be negative");
        }
        if (currency == null) {
            throw new IllegalArgumentException("Currency cannot be null");
        }
    }
    
    public static Amount of(BigDecimal value, Currency currency) {
        return new Amount(value, currency);
    }
    
    public static Amount of(String value, String currencyCode) {
        return new Amount(new BigDecimal(value), Currency.getInstance(currencyCode));
    }
    
    public Amount add(Amount other) {
        if (!this.currency.equals(other.currency)) {
            throw new IllegalArgumentException("Cannot add amounts with different currencies");
        }
        return new Amount(this.value.add(other.value), this.currency);
    }
    
    public Amount subtract(Amount other) {
        if (!this.currency.equals(other.currency)) {
            throw new IllegalArgumentException("Cannot subtract amounts with different currencies");
        }
        return new Amount(this.value.subtract(other.value), this.currency);
    }
    
    public boolean isGreaterThan(Amount other) {
        if (!this.currency.equals(other.currency)) {
            throw new IllegalArgumentException("Cannot compare amounts with different currencies");
        }
        return this.value.compareTo(other.value) > 0;
    }
    
    public boolean isZero() {
        return this.value.compareTo(BigDecimal.ZERO) == 0;
    }
}
