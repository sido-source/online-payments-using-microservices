package org.payment.authorization.domain;

import java.math.BigDecimal;
import java.util.Currency;

// Value Object - Money amount
public record Amount(BigDecimal value, Currency currency) {
    
    public Amount {
        if (value == null) {
            throw new IllegalArgumentException("Amount value cannot be null");
        }
        if (value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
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
    
    public boolean isGreaterThan(Amount other) {
        if (!this.currency.equals(other.currency)) {
            throw new IllegalArgumentException("Cannot compare amounts with different currencies");
        }
        return this.value.compareTo(other.value) > 0;
    }
    
    public String formatted() {
        return String.format("%s %s", value.toPlainString(), currency.getCurrencyCode());
    }
}
