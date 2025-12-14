package org.payment.processor.adyen.orchestrator;

public interface Reconciliation {
    int beforeAmountValue();
    int afterAmountValue();
    boolean isReconciled();
    boolean requiredNotification();
}
