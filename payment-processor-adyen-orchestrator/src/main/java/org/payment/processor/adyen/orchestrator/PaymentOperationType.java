package org.payment.processor.adyen.orchestrator;

public enum PaymentOperationType {
    AUTHORIZE,
    CAPTURE,
    REFUND,
    CANCEL,
    VERIFY
}
