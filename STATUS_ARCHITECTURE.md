# 4-Level Payment Status Architecture

## Overview
This document defines the status hierarchies across all 4 levels of the payment system, their audiences, and how they relate to each other.

---

## Level 0: PaymentAggregateRoot (Business + Operations View)

**Module**: `payment-module`  
**Audience**: Business users, Operations team, Customer Support, Developers  
**Purpose**: Overall payment lifecycle status - what business and customers care about

### PaymentStatus Enum

| Status | Business Meaning | When Used | Terminal | Audience |
|--------|------------------|-----------|----------|----------|
| `PENDING` | "Payment request received" | Initial state | No | All |
| `PROCESSING` | "Payment being processed" | During authorization/capture | No | All |
| `AUTHORIZED` | "Payment approved - funds reserved" | After successful authorization | No | All |
| `COMPLETED` | "Payment successful - transaction complete" | After successful capture | Yes | All |
| `FAILED` | "Payment failed permanently" | Authorization/capture failed | Yes | All |
| `CANCELLED` | "Payment cancelled" | User/system cancelled | Yes | All |
| `REFUNDED` | "Payment fully refunded" | Full refund completed | Yes | All |
| `PARTIALLY_REFUNDED` | "Payment partially refunded" | Partial refund completed | No | All |
| `PENDING_RECONCILIATION` | "Verifying payment status" | No response within timeout | No | Ops, Devs |
| `RECONCILED_SUCCESS` | "Payment verified and confirmed" | Reconciliation confirmed success | Yes | Ops, Devs |
| `RECONCILED_FAILED` | "Payment verification complete - failed" | Reconciliation confirmed failure | Yes | Ops, Devs |
| `DISPUTED` | "Payment disputed by customer" | Chargeback initiated | No | All |
| `EXPIRED` | "Authorization expired" | Auth not captured in time | Yes | All |

### Key Characteristics:
- **Simple, business-friendly language**
- **Hides technical complexity**
- **Meaningful to non-technical stakeholders**
- **Clear terminal states**

### Example Flow:
```
PENDING → PROCESSING → AUTHORIZED → PROCESSING → COMPLETED
                      ↓                            ↓
                   FAILED                      REFUNDED
```

### With Reconciliation:
```
PENDING → PROCESSING → PENDING_RECONCILIATION → RECONCILED_SUCCESS → PROCESSING → COMPLETED
                                               ↓
                                          RECONCILED_FAILED
```

---

## Level 1: AuthorizationAggregateRoot (Authorization Phase)

**Module**: `authorization-api`  
**Audience**: Developers, Operations team  
**Purpose**: Authorization-specific status - technical but business-focused

### AuthorizationStatus Enum

| Status | Technical Meaning | When Used | Notes |
|--------|------------------|-----------|-------|
| `STARTED` | Authorization request created | Initial state | Ready for processing |
| `SENT` | Sent to router/processor | After routing | NOT to PSP yet - to internal processor |
| `MONEY_BLOCKED` | Funds successfully reserved | PSP authorized | Success state |
| `AUTHORIZATION_FAILED` | Authorization failed | PSP declined or error | Failure state |

### Key Characteristics:
- **Technical authorization lifecycle**
- **Maps to payment operations**
- **Clear about internal routing vs PSP communication**
- **Developers understand this represents authorization phase only**

### Mapping to Level 0:
```
AuthorizationStatus          →  PaymentStatus
---------------------------------------------------
STARTED                      →  PROCESSING
SENT                         →  PROCESSING
MONEY_BLOCKED                →  AUTHORIZED
AUTHORIZATION_FAILED         →  FAILED
```

---

## Level 2: Router (Routing Layer)

**Module**: `PaymentRouter`  
**Audience**: Developers, Operations team  
**Purpose**: Technical routing status - did request get routed successfully?

### RouterStatus Enum

| Status | Technical Meaning | When Used | Can Retry |
|--------|------------------|-----------|-----------|
| `STARTED` | Router received request | Initial state | N/A |
| `PSP_SELECTED` | PSP processor selected | After routing logic | N/A |
| `FORWARDED` | Request sent to processor | After forwarding | N/A |
| `RESPONSE_RECEIVED` | Response received | Processor responded | No |
| `NO_ROUTE_AVAILABLE` | No suitable PSP found | No available processor | No |
| `ROUTING_FAILED` | Technical routing error | System error | Yes |
| `PROCESSOR_TIMEOUT` | Processor not responding | Timeout waiting | Yes |

### Key Characteristics:
- **Purely technical routing status**
- **Separate from payment business status**
- **Focuses on "did routing work?"**
- **Operations can monitor routing health**

### Mapping to Level 1:
```
RouterStatus                 →  AuthorizationStatus
---------------------------------------------------
STARTED                      →  STARTED
PSP_SELECTED                 →  STARTED
FORWARDED                    →  SENT
RESPONSE_RECEIVED            →  (depends on processor response)
NO_ROUTE_AVAILABLE           →  AUTHORIZATION_FAILED
ROUTING_FAILED               →  AUTHORIZATION_FAILED
PROCESSOR_TIMEOUT            →  AUTHORIZATION_FAILED (after retries)
```

---

## Level 3: PaymentEnvelope (PSP Technical Layer)

**Module**: `payment-processor-adyen-orchestrator`  
**Audience**: Developers only  
**Purpose**: PSP-specific technical status - detailed PSP communication state

### PaymentEnvelopeStatus Enum

| Status | Technical Meaning | When Used | Notes |
|--------|------------------|-----------|-------|
| `STARTED` | Processing started | Initial state | Internal |
| `SENT` | Request sent to PSP | After PSP API call | Waiting for PSP response |
| `COMPLETED` | PSP operation completed | PSP success | Success |
| `FAILED` | PSP operation failed | PSP error/decline | Failure |
| `RESPONSE_NOT_RECEIVED` | No response from PSP | Timeout/network | Needs reconciliation |

### Key Characteristics:
- **Most technical level**
- **PSP-specific**
- **Retry logic lives here**
- **Only developers work at this level**

### Mapping to Level 2:
```
PaymentEnvelopeStatus        →  RouterStatus
---------------------------------------------------
STARTED                      →  (internal to processor)
SENT                         →  (internal to processor)
COMPLETED                    →  RESPONSE_RECEIVED (success)
FAILED                       →  RESPONSE_RECEIVED (failure)
RESPONSE_NOT_RECEIVED        →  PROCESSOR_TIMEOUT
```

---

## Reconciliation Flow Across Levels

### Authorization Reconciliation Scenario

**Trigger**: PSP doesn't respond within 5 seconds during authorization

```
Level 3 (Orchestrator):
  SENT → (timeout) → RESPONSE_NOT_RECEIVED

Level 2 (Router):
  FORWARDED → PROCESSOR_TIMEOUT

Level 1 (Authorization):
  SENT → (timeout reported) → STARTED (unchanged, waiting)

Level 0 (Payment):
  PROCESSING → PENDING_RECONCILIATION
```

**Resolution via Webhook/File**:
```
Level 3 (Orchestrator):
  RESPONSE_NOT_RECEIVED → (webhook received) → reconcile() → COMPLETED

Level 2 (Router):
  PROCESSOR_TIMEOUT → RESPONSE_RECEIVED

Level 1 (Authorization):
  STARTED → MONEY_BLOCKED

Level 0 (Payment):
  PENDING_RECONCILIATION → RECONCILED_SUCCESS → AUTHORIZED
```

### Capture Reconciliation Scenario

**Trigger**: Capture request times out

```
Level 0 (Payment):
  AUTHORIZED → PROCESSING → PENDING_RECONCILIATION
  
[Wait for webhook/notification/batch file]

Level 0 (Payment):
  PENDING_RECONCILIATION → (reconciled) → COMPLETED
  
OR

Level 0 (Payment):
  PENDING_RECONCILIATION → (reconciled) → AUTHORIZED (capture failed)
```

### Amount Mismatch Reconciliation

**Trigger**: PSP captured different amount than requested

```
Level 3 (Orchestrator):
  Reconciliation.beforeAmountValue = 10000
  Reconciliation.afterAmountValue = 9950
  Reconciliation.isReconciled = false
  Reconciliation.requiredNotification = true

Level 0 (Payment):
  COMPLETED (success, but with reconciliation record)
  ReconciliationType.AMOUNT_MISMATCH
  ReconciliationResult.requiresManualReview = true
```

---

## Status Mapping Matrix

### Authorization Flow (Happy Path)

| Level | Status | Audience | Meaning |
|-------|--------|----------|---------|
| L0 | PENDING | All | "Payment received" |
| L1 | STARTED | Dev/Ops | "Authorization created" |
| L0 | PROCESSING | All | "Processing payment" |
| L2 | STARTED | Dev/Ops | "Routing started" |
| L2 | PSP_SELECTED | Dev/Ops | "PSP selected" |
| L2 | FORWARDED | Dev/Ops | "Sent to processor" |
| L1 | SENT | Dev/Ops | "Sent to processor" |
| L3 | SENT | Devs | "Sent to Adyen" |
| L3 | COMPLETED | Devs | "Adyen responded: success" |
| L2 | RESPONSE_RECEIVED | Dev/Ops | "Processor responded" |
| L1 | MONEY_BLOCKED | Dev/Ops | "Authorization successful" |
| L0 | AUTHORIZED | All | "Payment authorized" |

### Authorization Flow (With Reconciliation)

| Level | Status | Audience | Meaning |
|-------|--------|----------|---------|
| L0 | PENDING | All | "Payment received" |
| L0 | PROCESSING | All | "Processing payment" |
| L3 | SENT | Devs | "Sent to Adyen" |
| L3 | RESPONSE_NOT_RECEIVED | Devs | "No response within 5s" |
| L2 | PROCESSOR_TIMEOUT | Dev/Ops | "Processor timeout" |
| L0 | PENDING_RECONCILIATION | All | "Verifying status" |
| ... *(wait for webhook)* ... |
| L3 | (webhook) COMPLETED | Devs | "Webhook confirms success" |
| L1 | MONEY_BLOCKED | Dev/Ops | "Authorization confirmed" |
| L0 | RECONCILED_SUCCESS | All | "Payment verified - success" |
| L0 | AUTHORIZED | All | "Payment authorized" |

---

## Design Principles

### 1. Audience-Appropriate Granularity
- **Level 0**: Simple, business-friendly
- **Level 1**: Technical but operation-focused
- **Level 2**: Technical routing details
- **Level 3**: PSP-specific technical details

### 2. Clear Responsibility Boundaries
Each level owns its status transitions and doesn't leak implementation details upward.

### 3. Reconciliation Support
- Level 0 and Level 3 handle reconciliation
- Clear distinction between authorization and capture reconciliation
- Amount mismatch as special reconciliation type

### 4. Idempotency
All status transitions are idempotent and safe to replay.

### 5. Audit Trail
Every status change produces an event at that level.

---

## Usage Guidelines

### For Business Users
**Look at**: Level 0 (PaymentStatus)  
**Ignore**: All other levels  
**Key statuses**: PENDING, AUTHORIZED, COMPLETED, FAILED

### For Operations
**Look at**: Level 0 + Level 1 + Level 2  
**Monitor**: PENDING_RECONCILIATION, PROCESSOR_TIMEOUT, ROUTING_FAILED  
**Key concern**: Are payments getting stuck? Do we need manual intervention?

### For Developers
**Work with**: All levels  
**Debug flow**: L0 → L1 → L2 → L3 to trace issues  
**Key concern**: Why did this payment fail? What was the PSP response?

---

## Anti-Patterns

❌ **DO NOT** expose Level 3 statuses to business users  
❌ **DO NOT** use Level 0 statuses in PSP communication  
❌ **DO NOT** bypass levels (e.g., L0 → L3 directly)  
❌ **DO NOT** make Level 2 aware of PSP-specific logic  
❌ **DO NOT** handle reconciliation at Level 2  

## Best Practices

✅ **DO** use appropriate status level for audience  
✅ **DO** map statuses explicitly between levels  
✅ **DO** record events at each level  
✅ **DO** handle reconciliation at Level 0 and Level 3  
✅ **DO** keep routing logic PSP-agnostic  
