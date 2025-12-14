package org.payment;

// business statuses not technological
public enum AuthorizationStatus {
    STARTED,
    SENT, // to next app in flow but not to 3party yet, in order to know we have to investigate in logs of next apps
    MONEY_BLOCKED,
    AUTHORIZATION_FAILED
}
