package org.payment.processor.adyen.orchestrator;

public enum PspEventType {
    AUTHORISATION,
    CAPTURE,
    REFUND,
    CANCELLATION,
    NOTIFICATION_OF_CHARGEBACK,
    CHARGEBACK_REVERSED,
    CAPTURE_FAILED,
    REFUND_FAILED,
    TECHNICAL_CANCEL,
    WEBHOOK_RECEIVED
}
