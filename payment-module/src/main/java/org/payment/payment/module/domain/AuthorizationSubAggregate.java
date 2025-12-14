package org.payment.payment.module.domain;

/**
 * Placeholder for Authorization sub-aggregate
 * This links to Level 1: AuthorizationAggregateRoot
 */
public class AuthorizationSubAggregate {
    private String authorizationId;
    private String status;
    
    // This would reference the actual AuthorizationAggregateRoot from authorization-api module
    // For now, it's a placeholder to show the structure
}
