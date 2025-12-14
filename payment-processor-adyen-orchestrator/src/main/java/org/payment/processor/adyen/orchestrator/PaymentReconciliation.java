package org.payment.processor.adyen.orchestrator;

// Immutable implementation of Reconciliation
public record PaymentReconciliation(
    int beforeAmountValue,
    int afterAmountValue,
    boolean isReconciled,
    boolean requiredNotification
) implements Reconciliation {
    
    public PaymentReconciliation {
        if (beforeAmountValue < 0) {
            throw new IllegalArgumentException("Before amount value cannot be negative");
        }
        if (afterAmountValue < 0) {
            throw new IllegalArgumentException("After amount value cannot be negative");
        }
    }
    
    public static PaymentReconciliation of(int beforeAmount, int afterAmount) {
        boolean reconciled = (beforeAmount == afterAmount);
        boolean notification = !reconciled;
        return new PaymentReconciliation(beforeAmount, afterAmount, reconciled, notification);
    }
    
    public static PaymentReconciliation reconciled(int amount) {
        return new PaymentReconciliation(amount, amount, true, false);
    }
    
    public int getDiscrepancy() {
        return Math.abs(beforeAmountValue - afterAmountValue);
    }
}
