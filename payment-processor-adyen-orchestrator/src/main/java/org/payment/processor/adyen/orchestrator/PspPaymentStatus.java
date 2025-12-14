package org.payment.processor.adyen.orchestrator;

public enum PspPaymentStatus {
    PENDING,
    AUTHORIZED,
    CAPTURED,
    REFUSED,
    CANCELLED,
    REFUNDED,
    ERROR,
    EXPIRED,
    CHARGEBACK
}
