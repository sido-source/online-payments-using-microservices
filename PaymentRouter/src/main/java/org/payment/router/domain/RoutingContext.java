package org.payment.router.domain;

/**
 * Context needed for routing decisions
 */
public record RoutingContext(
    String authorizationId,
    String country,
    String paymentMethod,
    String currency,
    java.math.BigDecimal amount
) {
    
    public RoutingContext {
        if (authorizationId == null || authorizationId.isBlank()) {
            throw new IllegalArgumentException("Authorization ID cannot be blank");
        }
        if (country == null || country.isBlank()) {
            throw new IllegalArgumentException("Country cannot be blank");
        }
        if (paymentMethod == null || paymentMethod.isBlank()) {
            throw new IllegalArgumentException("Payment method cannot be blank");
        }
    }
    
    public static RoutingContext of(
        String authorizationId,
        String country,
        String paymentMethod,
        String currency,
        java.math.BigDecimal amount
    ) {
        return new RoutingContext(authorizationId, country, paymentMethod, currency, amount);
    }
}
