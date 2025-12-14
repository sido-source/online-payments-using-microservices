package org.payment.payment.module;


// we can have later many subroots and be able to track them all real-time
public class PaymentAggregateRoot {
    PaymentRootStatus paymentRootStatus;
    PaymentAggregateContext paymentAggregateContext; // this what is not changed between aggregates - is immutable, what about price of auth that can be splitted for 2 transactions
    OrderRef orderRef;
    AuthorizationAggregateRoot authorizationAggregateRoot;
    CaptureAggregateRoot captureAggregateRoot;
    RefundAggregateRoot refundAggregateRoot;
}
