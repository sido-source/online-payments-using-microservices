# Payment Processor Adyen Orchestrator - Domain Model

## Overview
This module implements the payment orchestration logic using Domain-Driven Design (DDD) principles.

## Domain Structure

### Aggregate Root
- **PaymentEnvelope**: Main aggregate that orchestrates the payment lifecycle
  - Maintains domain invariants
  - Coordinates state transitions
  - Records domain events
  - Enforces business rules

### Value Objects (Immutable)
- **PaymentContext**: Immutable command containing payment details
- **Amount**: Money value with currency
- **Country**: ISO country code representation
- **Debitor**: Customer/payer information
- **BillingAddress**: Address details
- **FailureReason**: Failure information with category
- **PaymentDomainEvent**: Domain event record
- **PspEvent**: PSP notification record
- **PaymentReconciliation**: Reconciliation implementation

### Enumerations
- **PaymentEnvelopeStatus**: STARTED, SENT, COMPLETED, FAILED, RESPONSE_NOT_RECEIVED
- **PaymentOperationType**: AUTHORIZE, CAPTURE, REFUND, CANCEL, VERIFY
- **PspProviderType**: ADYEN, STRIPE, PAYPAL, BRAINTREE
- **PaymentMethod**: CREDIT_CARD, DEBIT_CARD, BANK_TRANSFER, etc.
- **PspPaymentStatus**: PENDING, AUTHORIZED, CAPTURED, REFUSED, etc.
- **PaymentEventType**: Domain event types
- **PspEventType**: PSP event types
- **FailureCategory**: Categorizes failures with retry logic

### Entities
- **RetryPolicy**: Manages retry logic with configurable limits
- **PaymentHistory**: Event sourcing pattern - append-only event store

### Interface
- **Reconciliation**: Contract for reconciliation implementations

## DDD Patterns Applied

### 1. Aggregate Pattern
- PaymentEnvelope is the aggregate root
- Enforces consistency boundaries
- All modifications go through the aggregate root

### 2. Value Object Pattern
- Immutable objects (using records)
- Self-validating
- No identity, compared by value
- Examples: Amount, Country, PaymentContext

### 3. Entity Pattern
- RetryPolicy has identity and mutable state
- Lifecycle managed by the aggregate

### 4. Event Sourcing
- PaymentHistory maintains append-only event log
- Separate domain events and PSP events
- Enables full audit trail

### 5. Domain Events
- PaymentDomainEvent captures business events
- PspEvent captures external system events
- Immutable records with timestamps

### 6. Ubiquitous Language
- Clear, business-focused naming
- Reflects payment domain terminology
- Consistent across the codebase

## Key Business Rules

### State Transitions
1. Payment starts in STARTED status
2. After authorization request → SENT
3. Success → COMPLETED
4. Failure with retry → stays in current state, increments retry
5. Failure without retry → FAILED
6. Network/timeout → RESPONSE_NOT_RECEIVED

### Retry Logic
- Configured via RetryPolicy
- Only retryable failure categories allow retries
- Non-retryable: INSUFFICIENT_FUNDS, INVALID_CARD, FRAUD_DETECTED
- Retryable: NETWORK_ERROR, TIMEOUT, PSP_ERROR, TECHNICAL_ERROR

### Reconciliation
- Compares expected vs actual amounts
- Flags discrepancies for notification
- Immutable result

## Usage Example

```java
// Create payment context
Country country = Country.of("US", "United States");
Amount amount = Amount.of("100.00", "USD");
BillingAddress address = BillingAddress.of("123 Main St", "New York", "10001", country);
Debitor debitor = Debitor.of("CUST-001", "John Doe", "john@example.com", address);

PaymentContext context = PaymentContext.createForAuthorization(
    PspProviderType.ADYEN,
    country,
    PaymentMethod.CREDIT_CARD,
    amount,
    debitor
);

// Create payment envelope
RetryPolicy retryPolicy = new RetryPolicy(3);
PaymentEnvelope envelope = new PaymentEnvelope(context, retryPolicy);

// Process authorization
envelope.authorize();

// Handle success
envelope.markAuthorizationSucceeded();

// Or handle failure
FailureReason reason = FailureReason.of("TIMEOUT", "Connection timeout", FailureCategory.TIMEOUT);
envelope.fail(reason);

// Check if can retry
if (envelope.canRetry()) {
    envelope.authorize(); // Retry
}

// Add reconciliation
PaymentReconciliation reconciliation = PaymentReconciliation.of(10000, 10000);
envelope.attachReconciliation(reconciliation);
```

## Design Principles

### Immutability
- Value objects are immutable (using records)
- Changes create new instances
- Thread-safe by design

### Encapsulation
- Private fields with getters
- Business logic in domain objects
- No anemic domain model

### Fail-Fast Validation
- Constructor validation
- Immediate feedback on invalid state
- Clear error messages

### Single Responsibility
- Each class has one reason to change
- Clear separation of concerns
- Focused domain logic

### Tell, Don't Ask
- Objects do their own work
- Minimal getters
- Rich behavior over data structures
