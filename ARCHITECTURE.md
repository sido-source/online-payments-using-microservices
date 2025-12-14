# Online Payment Microservices - Architecture Overview

## Project Structure

```
online-payments-using-microservices/
├── authorization-api/                    [Level 1: Business Domain]
├── PaymentRouter/                        [Level 2: Routing Logic]
├── payment-processor-executor-adyen/     [Level 3: PSP Integration - Blocking]
├── payment-prcoessor-compensator-adyen-async/ [Level 3: PSP Integration - Async]
├── payment-processor-adyen-orchestrator/ [Level 3: PSP Lifecycle Management]
└── payment-adyen-common-model/          [Shared: Common PSP Models]
```

## Architecture Overview

### Three-Level Architecture

```
┌─────────────────────────────────────────────────────────────┐
│  LEVEL 1: Payment Root (Business Domain)                    │
│  ┌────────────────────────────────────────────────────────┐ │
│  │  authorization-api                                     │ │
│  │  - AuthorizationAggregateRoot                         │ │
│  │  - Customer, PaymentMethod, Amount                    │ │
│  │  - Business validation                                │ │
│  │  - Authorization status management                    │ │
│  └────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────┘
                            ↓
┌─────────────────────────────────────────────────────────────┐
│  LEVEL 2: Payment Router (Business Routing)                 │
│  ┌────────────────────────────────────────────────────────┐ │
│  │  PaymentRouter                                         │ │
│  │  - PSP selection logic                                │ │
│  │  - Business routing rules                             │ │
│  │  - No PSP-specific logic                              │ │
│  └────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────┘
                            ↓
┌─────────────────────────────────────────────────────────────┐
│  LEVEL 3: Payment Processor (PSP Integration)               │
│  ┌─────────────────────┬──────────────────┬───────────────┐ │
│  │ Orchestrator        │  Executor        │ Compensator   │ │
│  │ - PaymentEnvelope  │  - PSP API calls │ - Async PSP   │ │
│  │ - Retry logic      │  - Blocking ops  │   webhooks    │ │
│  │ - Reconciliation   │  - No decisions  │ - Idempotent  │ │
│  │ - PSP ACL          │                  │               │ │
│  └─────────────────────┴──────────────────┴───────────────┘ │
└─────────────────────────────────────────────────────────────┘
```

## Module Responsibilities

### 1. authorization-api (Level 1)
**Purpose**: Business payment authorization entry point

**Responsibilities:**
- Validate authorization requests
- Manage Customer information
- Handle PaymentMethod validation
- Enforce authorization business rules
- Record authorization events
- Maintain authorization state

**Domain Model:**
- `AuthorizationAggregateRoot` - Main aggregate
- `Customer` - Customer information
- `PaymentMethod` - Payment instrument
- `Amount` - Money value
- `AuthorizationStatus` - Business states
- `PaymentHistory` - Event store

**Does NOT:**
- Make PSP routing decisions
- Call PSP APIs
- Handle retries
- Process async notifications

---

### 2. PaymentRouter (Level 2)
**Purpose**: Business-driven PSP routing

**Responsibilities:**
- Select appropriate PSP processor
- Apply business routing rules
- Route based on: country, payment method, amount, business rules
- Transform Customer → Debitor for processor layer

**Does NOT:**
- Validate authorization requests
- Make PSP API calls
- Interpret PSP responses
- Handle payment lifecycle

---

### 3. payment-processor-adyen-orchestrator (Level 3)
**Purpose**: PSP payment lifecycle management

**Responsibilities:**
- Orchestrate payment processing flow
- Interpret PSP responses
- Apply retry logic
- Manage reconciliation
- Coordinate Executor and Compensator
- Emit payment domain events
- Implement PSP anti-corruption layer

**Domain Model:**
- `PaymentEnvelope` - Aggregate root
- `PaymentContext` - Payment details
- `Debitor` - Party being charged
- `RetryPolicy` - Retry logic
- `Reconciliation` - Amount matching
- `PaymentHistory` - Dual event streams

**Does NOT:**
- Make blocking PSP calls directly
- Handle customer management
- Make routing decisions

---

### 4. payment-processor-executor-adyen (Level 3)
**Purpose**: Execute blocking PSP API calls

**Responsibilities:**
- Make synchronous calls to Adyen API
- Return raw PSP responses
- Handle PSP SDK integration
- Map PSP models to internal DTOs

**Does NOT:**
- Interpret PSP responses
- Make business decisions
- Handle retries
- Process async notifications

---

### 5. payment-prcoessor-compensator-adyen-async (Level 3)
**Purpose**: Handle asynchronous PSP notifications

**Responsibilities:**
- Receive PSP webhooks/callbacks
- Validate PSP signatures
- Normalize PSP events
- Forward to orchestrator
- Ensure idempotency

**Does NOT:**
- Make blocking PSP calls
- Change payment state directly
- Make business decisions

---

### 6. payment-adyen-common-model (Shared)
**Purpose**: Shared Adyen-specific models

**Responsibilities:**
- Common Adyen DTOs
- Shared PSP mappings
- Adyen-specific constants

---

## Data Flow

### Synchronous Authorization Flow

```
1. Client → Authorization API
   POST /authorize { customer, paymentMethod, amount }

2. Authorization API
   - Creates AuthorizationAggregateRoot
   - Validates request
   - Records events
   - Status: STARTED

3. Authorization API → Router
   - Routes to appropriate PSP
   - Transforms Customer → Debitor

4. Router → Processor Orchestrator
   - Creates PaymentEnvelope
   - Creates PaymentContext

5. Orchestrator → Executor
   - Requests PSP authorization

6. Executor → Adyen API
   - Makes blocking API call

7. Adyen API → Executor
   - Returns response

8. Executor → Orchestrator
   - Returns raw PSP response

9. Orchestrator
   - Interprets response
   - Updates PaymentEnvelope status
   - Records events
   - Applies retry if needed

10. Orchestrator → Authorization API
    - Reports final status

11. Authorization API
    - Updates AuthorizationStatus
    - Status: MONEY_BLOCKED or FAILED

12. Authorization API → Client
    - Returns response
```

### Asynchronous Notification Flow

```
1. Adyen → Compensator
   POST /webhook { notification }

2. Compensator
   - Validates signature
   - Normalizes event
   - Creates PspEvent

3. Compensator → Orchestrator
   - Forwards normalized event

4. Orchestrator
   - Correlates with existing payment
   - Updates PaymentEnvelope
   - Records PspEvent
   - Applies reconciliation

5. Orchestrator → Authorization API (optional)
   - Updates final status if needed
```

## Domain Transformations

### Customer → Debitor
- **Where**: Router → Orchestrator boundary
- **Why**: Different bounded contexts, different language
- **How**: Explicit transformation layer

```java
// Authorization API (Level 1)
Customer customer = Customer.of(
    "CUST-001", "John", "Doe", "john@example.com", address
);

// Processor Orchestrator (Level 3)
Debitor debitor = Debitor.of(
    "CUST-001", "John Doe", "john@example.com", billingAddress
);
```

## State Management

### Authorization States (Business)
- `STARTED` - Authorization request created
- `SENT` - Sent to router/processor (not PSP yet)
- `MONEY_BLOCKED` - Funds successfully reserved
- `AUTHORIZATION_FAILED` - Authorization failed

### Payment Envelope States (Technical)
- `STARTED` - Payment processing started
- `SENT` - Request sent to PSP
- `COMPLETED` - PSP operation completed
- `FAILED` - PSP operation failed
- `RESPONSE_NOT_RECEIVED` - Timeout/network error

## Event Sourcing

### Authorization API Events
- Business-focused events
- Single event stream
- Authorization lifecycle

### Processor Orchestrator Events
- Dual event streams:
  - **Domain Events**: Business payment events
  - **PSP Events**: Technical PSP notifications
- Complete audit trail
- Event correlation

## Design Principles

### 1. Separation of Concerns
Each module has a single, well-defined responsibility.

### 2. Bounded Contexts (DDD)
- Authorization API: Business authorization context
- Processor: Payment processing context
- Different ubiquitous languages

### 3. Anti-Corruption Layer
Orchestrator protects domain from PSP-specific changes.

### 4. Event Sourcing
All state changes produce immutable events.

### 5. Aggregate Pattern
Each layer has its aggregate root enforcing invariants.

### 6. Value Objects
Immutable, self-validating value objects throughout.

## Testing Strategy

### Authorization API
- Unit tests for aggregate logic
- State transition tests
- Validation tests

### Router
- Routing rule tests
- Transformation tests

### Orchestrator
- Lifecycle tests
- Retry logic tests
- Reconciliation tests
- Event correlation tests

### Executor
- PSP API integration tests
- Error handling tests

### Compensator
- Webhook validation tests
- Idempotency tests

## Deployment Considerations

### Microservices Structure
Each module can be deployed as a separate microservice:
- `authorization-service`
- `router-service`
- `processor-orchestrator-service`
- `processor-executor-service`
- `processor-compensator-service`

### Communication
- Sync: REST/gRPC for request-response
- Async: Message queue (Kafka, RabbitMQ) for events

### Scalability
- Authorization API: Stateless, horizontal scaling
- Router: Stateless, horizontal scaling
- Orchestrator: Stateful (event store), careful scaling
- Executor: Stateless, rate-limited by PSP
- Compensator: Idempotent, horizontal scaling

## Common Patterns

### Circuit Breaker
Applied in Executor for PSP API calls.

### Retry with Backoff
Managed by Orchestrator with configurable RetryPolicy.

### Idempotency
Enforced in Compensator for webhook handling.

### Event Sourcing
Used in both Authorization API and Orchestrator.

### Saga Pattern
Orchestrator manages distributed transaction saga.

## Anti-Patterns to Avoid

❌ Sharing aggregate roots between layers  
❌ Making PSP calls from Authorization API  
❌ Business logic in Executor  
❌ Retry logic in Executor  
❌ State changes outside aggregate roots  
❌ Direct PSP model exposure to business layer  

## Extension Guide

### Adding New PSP (e.g., Stripe)
1. Create `payment-processor-executor-stripe`
2. Create `payment-processor-compensator-stripe-async`
3. Create `payment-processor-stripe-orchestrator`
4. Update Router with Stripe routing rules
5. Keep Authorization API unchanged

### Adding New Payment Operation (e.g., Refund)
1. Add to Authorization API state machine
2. Update Orchestrator with refund logic
3. Add Executor refund operation
4. Add Compensator refund webhook handling

### Adding New Payment Method
1. Add to Authorization API PaymentMethodType
2. Update Router routing rules if needed
3. Orchestrator handles generically

## Monitoring & Observability

### Key Metrics
- Authorization success rate
- PSP response times
- Retry counts
- Reconciliation success rate
- Webhook delivery success

### Distributed Tracing
- Trace ID flows through all layers
- Correlation with events

### Logging
- Structured logging at each layer
- Event logging for audit

## Security Considerations

### PCI Compliance
- No card data in Authorization API logs
- Masked card numbers only
- PSP handles sensitive data

### Authentication
- API authentication at Authorization API
- PSP credentials in Executor only

### Data Privacy
- Customer PII encrypted at rest
- Minimal data exposure between layers

---

## Summary

This architecture provides:
- ✅ Clear separation of concerns
- ✅ Independent deployment
- ✅ Business and technical layer isolation
- ✅ PSP vendor flexibility
- ✅ Event-driven design
- ✅ Domain-driven design principles
- ✅ Testability
- ✅ Scalability

For detailed information:
- `/authorization-api/README.md` - Authorization domain
- `/payment-processor-adyen-orchestrator/DOMAIN_MODEL.md` - Orchestrator domain
- `/DOMAIN_TRANSFORMATION.md` - Cross-layer transformations
- `/readMe.md` - Architectural principles
