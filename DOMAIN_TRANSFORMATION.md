# Domain Model Comparison: Authorization API vs Processor Orchestrator

## Overview
This document illustrates the domain transformation between Level 1 (Authorization API) and Level 3 (Processor Orchestrator), highlighting the architectural abstraction and domain language evolution.

## Side-by-Side Comparison

### Aggregate Roots

| Authorization API (Level 1) | Processor Orchestrator (Level 3) |
|----------------------------|-----------------------------------|
| `AuthorizationAggregateRoot` | `PaymentEnvelope` |
| Focuses on authorization business | Focuses on PSP communication lifecycle |
| Business validation and routing prep | PSP interaction, retry, reconciliation |

### Status Enums

| Authorization API | Processor Orchestrator |
|------------------|------------------------|
| `AuthorizationStatus` | `PaymentEnvelopeStatus` |
| - STARTED | - STARTED |
| - SENT (to router) | - SENT (to PSP) |
| - MONEY_BLOCKED | - COMPLETED |
| - AUTHORIZATION_FAILED | - FAILED |
| | - RESPONSE_NOT_RECEIVED |

**Key Difference**: Authorization is about business state, Envelope is about technical PSP state.

### Domain Entities

| Authorization API | Processor Orchestrator | Transformation |
|------------------|------------------------|----------------|
| `Customer` | `Debitor` | Business → Payment Domain |
| - customerId | - customerId | Direct mapping |
| - firstName, lastName | - name (combined) | Transformation |
| - email | - email | Direct mapping |
| - CustomerAddress | - BillingAddress | Semantic change |

### Value Objects

| Authorization API | Processor Orchestrator | Notes |
|------------------|------------------------|-------|
| `Amount` | `Amount` | Similar but may have different operations |
| `PaymentMethod` | `PaymentMethod` | May have PSP-specific attributes |
| `RequestId` | Part of context | Authorization ID |
| `ErrorMessage` | `FailureReason` | More PSP-focused |

### Event Types

| Authorization API | Processor Orchestrator |
|------------------|------------------------|
| `AuthorizationEvent` | `PaymentDomainEvent` + `PspEvent` |
| Business events only | Business + PSP technical events |
| Single event stream | Dual event streams |

## Architectural Layers

```
┌─────────────────────────────────────────────────────────────┐
│  Level 1: Authorization API (Business Domain)               │
│  ┌────────────────────────────────────────────────────────┐ │
│  │ AuthorizationAggregateRoot                             │ │
│  │  - Customer                                            │ │
│  │  - PaymentMethod                                       │ │
│  │  - Amount                                              │ │
│  │  - AuthorizationStatus (STARTED, SENT, MONEY_BLOCKED)│ │
│  └────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────┘
                            ↓
                     [Router Layer]
                            ↓
┌─────────────────────────────────────────────────────────────┐
│  Level 3: Processor Orchestrator (Payment Processing)       │
│  ┌────────────────────────────────────────────────────────┐ │
│  │ PaymentEnvelope                                        │ │
│  │  - PaymentContext                                      │ │
│  │    - Debitor (transformed from Customer)              │ │
│  │    - PaymentMethod                                     │ │
│  │    - Amount                                            │ │
│  │    - PspProviderType                                   │ │
│  │  - PaymentEnvelopeStatus (SENT, COMPLETED, FAILED)   │ │
│  │  - RetryPolicy                                         │ │
│  │  - Reconciliation                                      │ │
│  └────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────┘
```

## Domain Language Evolution

### Authorization API (Business Language)
- **Customer** - The person making the payment
- **Authorization** - Business approval to proceed
- **Money Blocked** - Funds reserved successfully
- **Payment Method** - How customer wants to pay

### Processor Orchestrator (Payment Processing Language)
- **Debitor** - The party being charged (payment term)
- **Payment Context** - Complete payment operation details
- **Envelope** - Container for payment processing state
- **PSP Provider** - Third-party payment service provider
- **Reconciliation** - Matching expected vs actual amounts

## Transformation Examples

### Example 1: Customer to Debitor

**Authorization API:**
```java
Customer customer = Customer.of(
    "CUST-001",
    "John",
    "Doe",
    "john@example.com",
    CustomerAddress.of("123 Main St", "New York", "10001", "US")
);
```

**Processor Orchestrator:**
```java
Debitor debitor = Debitor.of(
    "CUST-001",
    "John Doe",  // Combined name
    "john@example.com",
    BillingAddress.of("123 Main St", "New York", "10001", Country.of("US", "United States"))
);
```

### Example 2: State Progression

**Authorization API Flow:**
```
STARTED → validate() → routeToPsp() → SENT
```

**Processor Orchestrator Flow:**
```
STARTED → authorize() → SENT → markAuthorizationSucceeded() → COMPLETED
```

### Example 3: Error Handling

**Authorization API:**
```java
ErrorMessage error = ErrorMessage.businessError(
    4001,
    "Insufficient funds"
);
authorization.fail(error);
```

**Processor Orchestrator:**
```java
FailureReason reason = FailureReason.of(
    "INSUFFICIENT_FUNDS",
    "Card has insufficient funds",
    FailureCategory.INSUFFICIENT_FUNDS
);
envelope.fail(reason);
```

## Conceptual Differences

### Authorization API Concerns
1. **Business validation** - Is this a valid payment request?
2. **Customer verification** - Is the customer legitimate?
3. **Pre-routing validation** - Can we proceed to routing?
4. **Authorization state** - What's the business status?

### Processor Orchestrator Concerns
1. **PSP communication** - How do we talk to Adyen/Stripe?
2. **Retry logic** - Should we retry this operation?
3. **State reconciliation** - Does our state match PSP state?
4. **Event correlation** - How do sync and async events relate?
5. **Anti-corruption layer** - How do we protect from PSP changes?

## Why Two Different Models?

### Separation of Concerns
- **Authorization API** owns business authorization logic
- **Processor Orchestrator** owns PSP integration complexity
- Changes in PSP logic don't affect authorization business rules
- Changes in authorization rules don't affect PSP communication

### Different Lifecycles
- Authorization: Fast, synchronous, business-focused
- Processing: Can be async, retry-heavy, technically complex

### Different Audiences
- Authorization API: Business analysts, product owners understand this
- Processor Orchestrator: Payment engineers, PSP integrators understand this

### Bounded Contexts (DDD)
- Authorization is one bounded context
- Payment Processing is another bounded context
- Each has its own ubiquitous language

## Integration Points

### How They Connect

1. **Authorization API** creates authorization aggregate
2. **Router** reads authorization, makes routing decision
3. **Router** transforms data for processor layer
4. **Processor Orchestrator** receives transformed data
5. **Processor Orchestrator** communicates with PSP
6. **Processor Orchestrator** reports back to authorization

### Data Flow

```
Customer (Authorization) 
    ↓ [Router Transformation]
Debitor (Processor)
    ↓ [PSP Executor]
PSP API Call
    ↓ [PSP Response]
Payment Status (Processor)
    ↓ [Status Report]
Authorization Status Update
```

## Anti-Patterns

❌ **DO NOT** use Customer in Processor Orchestrator  
❌ **DO NOT** use Debitor in Authorization API  
❌ **DO NOT** share aggregate roots between layers  
❌ **DO NOT** expose PSP details to Authorization API  
❌ **DO NOT** expose business validation to Processor  

## Best Practices

✅ **DO** use explicit transformation layers  
✅ **DO** keep domain languages separate  
✅ **DO** respect bounded context boundaries  
✅ **DO** use immutable value objects for data transfer  
✅ **DO** record events at each layer  

## Summary

The Authorization API and Processor Orchestrator represent **different bounded contexts** in the payment system:

- **Authorization API**: Business-level payment authorization
- **Processor Orchestrator**: Technical PSP integration and lifecycle management

The transformation from Customer to Debitor is **intentional** and represents:
- Domain language evolution
- Architectural layer separation
- Bounded context boundaries
- Separation of concerns

This design allows:
- Independent evolution of each layer
- Clear responsibility boundaries
- Better testability
- Reduced coupling
- Domain-driven design principles
