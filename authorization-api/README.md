# Authorization API - Domain Model

## Overview
The Authorization API module is the **Level 1 Payment Root** in the payment processing architecture. It represents the entry point for payment authorization requests and owns the core authorization aggregate.

## Purpose
This module:
- Validates incoming authorization requests
- Maintains the authorization aggregate state
- Enforces business invariants at the authorization level
- Records authorization lifecycle events
- Prepares data for routing to PSP processors

## Domain Structure

### Aggregate Root
**AuthorizationAggregateRoot** - The core business entity
- Owns the authorization lifecycle
- Enforces state transitions
- Validates business rules
- Records domain events
- Maintains authorization history

### Value Objects (Immutable)
All value objects use Java records for immutability:

- **RequestId** - Unique identifier for authorization requests
- **Customer** - Customer information (pre-transformation to Debitor)
- **CustomerAddress** - Customer's address details
- **PaymentMethod** - Payment instrument information
- **Amount** - Money value with currency
- **ErrorMessage** - Error information with categorization
- **AuthorizationEvent** - Domain event record

### Enumerations
- **AuthorizationStatus** - Business states (not technical states)
  - `STARTED` - Initial state
  - `SENT` - Routed to PSP processor (not to 3rd party yet)
  - `MONEY_BLOCKED` - Authorization successful, funds reserved
  - `AUTHORIZATION_FAILED` - Authorization failed
  
- **AuthorizationEventType** - Event types in authorization lifecycle
- **PaymentMethodType** - Types of payment instruments
- **ErrorCategory** - Error classification with retry logic

### Entities
- **PaymentHistory** - Event store for authorization events (append-only)

## Architectural Boundaries

### What Authorization API IS Responsible For
✅ Validating authorization requests  
✅ Customer data management at authorization level  
✅ Payment method validation  
✅ Amount validation  
✅ Authorization state transitions  
✅ Recording authorization events  
✅ Enforcing authorization business rules  

### What Authorization API IS NOT Responsible For
❌ PSP routing decisions (Router's job)  
❌ PSP-specific logic (Processor's job)  
❌ Interpreting PSP responses (Orchestrator's job)  
❌ Async PSP notifications (Compensator's job)  
❌ Retry logic (Orchestrator's job)  
❌ Reconciliation (Orchestrator's job)  

## Domain Transformation

### Customer → Debitor Transformation
The authorization layer works with **Customer**, which contains:
- Customer identity
- Contact information
- Billing address

Later in the payment processing flow (Level 3), this transforms into **Debitor** in the processor-orchestrator, which:
- Represents the party being charged
- May have additional payment-specific attributes
- Is optimized for PSP communication

This is a **cross-domain transformation** and is intentional:
- Authorization layer uses business language (Customer)
- Payment processing layer uses payment domain language (Debitor)
- Transformation happens at the boundary between layers

## State Machine

```
STARTED
   ↓ validate()
   ↓ routeToPsp()
SENT
   ↓ markMoneyBlocked()
MONEY_BLOCKED (success)

STARTED/SENT
   ↓ fail(error)
AUTHORIZATION_FAILED
```

### State Transition Rules
1. **STARTED** → Can validate, route, or fail
2. **SENT** → Can block money or fail
3. **MONEY_BLOCKED** → Terminal success state (cannot fail or cancel)
4. **AUTHORIZATION_FAILED** → Terminal failure state

### Business Invariants
- Cannot transition from MONEY_BLOCKED to FAILED
- Cannot cancel after money is blocked
- Must provide error when failing
- Events are always recorded for state changes

## Usage Example

```java
// Create customer
CustomerAddress address = CustomerAddress.of(
    "123 Main St", 
    "New York", 
    "10001", 
    "US"
);

Customer customer = Customer.of(
    "CUST-001",
    "John",
    "Doe",
    "john@example.com",
    address
);

// Create payment method
PaymentMethod paymentMethod = PaymentMethod.creditCard(
    "**** **** **** 1234",
    "12",
    "2025",
    "John Doe"
);

// Create amount
Amount amount = Amount.of("100.00", "USD");

// Create authorization aggregate
AuthorizationAggregateRoot authorization = new AuthorizationAggregateRoot(
    customer,
    paymentMethod,
    amount
);

// Validate request
authorization.validate();

// Route to PSP processor
authorization.routeToPsp();

// On success from PSP
authorization.markMoneyBlocked();

// On failure from PSP
ErrorMessage error = ErrorMessage.businessError(
    4001,
    "Insufficient funds"
);
authorization.fail(error);
```

## Event Sourcing

The module uses event sourcing through `PaymentHistory`:
- All state changes produce events
- Events are append-only
- Full audit trail maintained
- Events can be used for replay/debugging

### Event Types
- `AUTHORIZATION_REQUESTED` - Initial request received
- `VALIDATION_STARTED` - Validation began
- `VALIDATION_SUCCEEDED` - Validation passed
- `VALIDATION_FAILED` - Validation failed
- `ROUTED_TO_PSP` - Sent to PSP processor
- `MONEY_BLOCKED` - Funds successfully reserved
- `AUTHORIZATION_SUCCEEDED` - Authorization complete
- `AUTHORIZATION_FAILED` - Authorization failed
- `AUTHORIZATION_CANCELLED` - Cancelled by user

## Design Principles

### 1. Aggregate Pattern
- AuthorizationAggregateRoot is the consistency boundary
- All mutations go through the aggregate
- Invariants are enforced within the aggregate

### 2. Value Object Pattern
- Immutable by design (using records)
- Self-validating in constructors
- No identity, compared by value

### 3. Domain Events
- Every state change produces an event
- Events are immutable
- Events include timestamps and descriptions

### 4. Ubiquitous Language
- Uses business terminology (Customer, not User)
- Reflects authorization domain language
- Clear distinction from payment processing terms

### 5. Fail-Fast Validation
- Constructor validation
- State transition validation
- Clear, descriptive error messages

## Integration with Other Modules

### With Payment Router (Level 2)
Router receives authorization aggregate and:
- Reads customer information
- Reads payment method
- Reads amount
- Makes routing decisions based on business rules
- Does NOT modify authorization state

### With Payment Processor (Level 3)
Processor orchestrator transforms:
- Customer → Debitor
- Adds PSP-specific context
- Manages PSP communication
- Reports back success/failure to authorization

## Error Handling

### Error Categories
1. **VALIDATION** - Request validation errors (not retryable)
2. **BUSINESS_RULE** - Business rule violations (not retryable)
3. **TECHNICAL** - Technical failures (retryable)
4. **NETWORK** - Network issues (retryable)
5. **TIMEOUT** - Timeout errors (retryable)
6. **PSP_ERROR** - PSP-side errors (retryable)

### Retry Logic
- Authorization API does NOT handle retries
- It provides retry information via `ErrorMessage.isRetryable()`
- Orchestrator decides whether to retry

## Testing Strategy

### Unit Tests
- Test aggregate state transitions
- Test validation logic
- Test invariant enforcement
- Test event recording

### Integration Tests
- Test with Router
- Test transformation to Debitor
- Test error scenarios

## Anti-Patterns to Avoid

❌ **DO NOT** make PSP calls from Authorization API  
❌ **DO NOT** implement routing logic here  
❌ **DO NOT** interpret PSP-specific responses  
❌ **DO NOT** implement retry logic  
❌ **DO NOT** handle async notifications  
❌ **DO NOT** expose mutable state outside aggregate  

## Extension Points

### Adding New Payment Methods
1. Add to `PaymentMethodType` enum
2. Extend `PaymentMethod` validation if needed
3. Add factory method to `PaymentMethod`

### Adding New Validation Rules
1. Implement in `validate()` method
2. Record appropriate events
3. Fail with descriptive error

### Adding New Error Categories
1. Add to `ErrorCategory` enum
2. Specify retry behavior
3. Create factory methods in `ErrorMessage`

## Module Dependencies

```
authorization-api
  ↓
No external module dependencies
(This is Level 1 - top of the architecture)
```

## Next Steps

After authorization is validated and routed:
1. **Router** (Level 2) receives the authorization
2. **Router** applies business routing rules
3. **Router** selects appropriate PSP processor
4. **Processor Orchestrator** (Level 3) transforms Customer → Debitor
5. **Processor Executor** (Level 3) makes PSP calls
6. **Processor Compensator** (Level 3) handles async responses

---

**Remember**: Authorization API is about **business authorization**, not technical PSP communication. Keep it clean, focused, and business-centric.
