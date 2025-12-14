package org.payment.processor.adyen.orchestrator;

// Immutable command - Value Object
public record PaymentContext(
    PaymentOperationType operationType,
    PspProviderType pspProviderType,
    Country country,
    PaymentMethod paymentMethod,
    Amount amount,
    Debitor debitor,
    PspPaymentStatus pspPaymentStatus
) {
    
    public PaymentContext {
        if (operationType == null) {
            throw new IllegalArgumentException("Operation type cannot be null");
        }
        if (pspProviderType == null) {
            throw new IllegalArgumentException("PSP provider type cannot be null");
        }
        if (country == null) {
            throw new IllegalArgumentException("Country cannot be null");
        }
        if (paymentMethod == null) {
            throw new IllegalArgumentException("Payment method cannot be null");
        }
        if (amount == null) {
            throw new IllegalArgumentException("Amount cannot be null");
        }
        if (debitor == null) {
            throw new IllegalArgumentException("Debitor cannot be null");
        }
        // pspPaymentStatus can be null initially
    }
    
    public static PaymentContext createForAuthorization(
        PspProviderType pspProviderType,
        Country country,
        PaymentMethod paymentMethod,
        Amount amount,
        Debitor debitor
    ) {
        return new PaymentContext(
            PaymentOperationType.AUTHORIZE,
            pspProviderType,
            country,
            paymentMethod,
            amount,
            debitor,
            null
        );
    }
    
    public PaymentContext withPspStatus(PspPaymentStatus newStatus) {
        return new PaymentContext(
            this.operationType,
            this.pspProviderType,
            this.country,
            this.paymentMethod,
            this.amount,
            this.debitor,
            newStatus
        );
    }
    
    public PaymentContext withOperationType(PaymentOperationType newOperationType) {
        return new PaymentContext(
            newOperationType,
            this.pspProviderType,
            this.country,
            this.paymentMethod,
            this.amount,
            this.debitor,
            this.pspPaymentStatus
        );
    }
}
