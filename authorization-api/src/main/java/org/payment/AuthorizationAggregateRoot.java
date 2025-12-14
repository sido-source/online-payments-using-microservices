package org.payment;

public class AuthorizationAggregateRoot {

    RequestId requestId;
    AuthorizationStatus authorizationStatus;
    Customer customer;
    PaymentMethod paymentMethod;
    Amount amount;
    private PaymentHistory history;
    ErrorMessage errorMessage;
}
