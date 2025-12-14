package org.payment.payment.module.domain;

import java.math.BigDecimal;
import java.util.Currency;

/**
 * Immutable payment context - what doesn't change during payment lifecycle
 */
public record PaymentContext(
    String customerId,
    String customerName,
    String customerEmail,
    BigDecimal amount,
    Currency currency,
    String paymentMethodType,
    String merchantId
) {
    
    public PaymentContext {
        if (customerId == null || customerId.isBlank()) {
            throw new IllegalArgumentException("Customer ID cannot be blank");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        if (currency == null) {
            throw new IllegalArgumentException("Currency cannot be null");
        }
        if (paymentMethodType == null || paymentMethodType.isBlank()) {
            throw new IllegalArgumentException("Payment method type cannot be blank");
        }
    }
    
    public static PaymentContext of(
        String customerId,
        String customerName,
        String customerEmail,
        BigDecimal amount,
        String currencyCode,
        String paymentMethodType,
        String merchantId
    ) {
        return new PaymentContext(
            customerId,
            customerName,
            customerEmail,
            amount,
            Currency.getInstance(currencyCode),
            paymentMethodType,
            merchantId
        );
    }
}
