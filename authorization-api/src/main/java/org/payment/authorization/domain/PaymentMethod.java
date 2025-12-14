package org.payment.authorization.domain;

// Value Object - Payment method information
public record PaymentMethod(
    PaymentMethodType type,
    String maskedNumber,
    String expiryMonth,
    String expiryYear,
    String cardHolderName
) {
    
    public PaymentMethod {
        if (type == null) {
            throw new IllegalArgumentException("Payment method type cannot be null");
        }
        
        if (type == PaymentMethodType.CREDIT_CARD || type == PaymentMethodType.DEBIT_CARD) {
            if (maskedNumber == null || maskedNumber.isBlank()) {
                throw new IllegalArgumentException("Card number cannot be blank for card payments");
            }
            if (expiryMonth == null || expiryYear == null) {
                throw new IllegalArgumentException("Expiry date required for card payments");
            }
        }
    }
    
    public static PaymentMethod creditCard(String maskedNumber, String expiryMonth, String expiryYear, String cardHolderName) {
        return new PaymentMethod(PaymentMethodType.CREDIT_CARD, maskedNumber, expiryMonth, expiryYear, cardHolderName);
    }
    
    public static PaymentMethod debitCard(String maskedNumber, String expiryMonth, String expiryYear, String cardHolderName) {
        return new PaymentMethod(PaymentMethodType.DEBIT_CARD, maskedNumber, expiryMonth, expiryYear, cardHolderName);
    }
    
    public static PaymentMethod bankTransfer() {
        return new PaymentMethod(PaymentMethodType.BANK_TRANSFER, null, null, null, null);
    }
    
    public boolean isCard() {
        return type == PaymentMethodType.CREDIT_CARD || type == PaymentMethodType.DEBIT_CARD;
    }
}
