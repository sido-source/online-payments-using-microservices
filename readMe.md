

In order to know what to do, what decisions to make and how to structure the code, we need to understand the domain and its flows
We have to make sure we solve the right problems on the right level of abstraction 
    - router assumes that payment has valid:
        - customer
        - payment method
        - amount
        - currency
        - pspType
    - router should not care about customer related stuff, it should just route to the correct psp processor implementation based on the business rules
    - processor executor should not cate about interpreting psp responses, it should just execute the blocking calls to psp api and then return responses to orchestrator
    - processor compensator should not care about blocking calls, it should just handle async notifications from psp and update orchestrator about the final status
    - orchestrator should takes care about interpreting psp responses, making retires, acl-psp related stuff with transmitting repose to router or emits async events

When we know domain we know that sometimes we have some cross domain problems like in authorization-api (lvl 1) there is a concept of customer but later on it transforms to debitor in payment-processor-api (lvl 3)


1 lvl    Payment Root
2 lvl    Payment Router - business object + psp processor routing
3 lvl    Payment Processor Executor - psp blocking specific implementation
3 lvl    Payment Processor Compensator - psp async agnostic implementation
3 lvl    Payment Processor Orchestrator - it manages the payment processor executor and compensator for given pspType

Below is a **final, clean README structure** you can drop into the repo.
It is **architecture-first**, **developer-oriented**, and includes **practical development hints**.
The tags section is removed entirely.

This reads like something you’d expect in a serious payment system codebase.

---

# Payment Processing Architecture

## 1. Purpose

This document describes the **core architecture and responsibility boundaries** of the payment processing system.

Its goal is to:

* Ensure we solve the **right problems**
* At the **right level of abstraction**
* With **clear ownership** of decisions and state

This README is **not** a feature list and **not** a product scope document.
It defines **how the system is structured** and **how developers should extend it safely**.

---

## 2. Core Principles

* Separation of concerns is mandatory
* Business decisions must not leak into PSP integrations
* PSP SDKs are isolated behind explicit boundaries
* Payment state transitions are explicit and controlled
* Async and sync flows are treated as first-class citizens

**If a component is unsure whether it should do something — it probably should not.**

---

## 3. High-Level Flow

1. A valid payment request enters the system
2. The payment is routed to the correct PSP processor
3. Blocking PSP calls are executed
4. Responses are interpreted and state is updated
5. Async PSP notifications are reconciled
6. Final payment state is emitted as events

---

## 4. Architectural Levels

```
Level 1: Payment Root
  - Payment aggregate
  - Source of truth for payment state

Level 2: Payment Router
  - Business routing
  - PSP selection

Level 3: Payment Processor
  - Executor (blocking PSP calls)
  - Compensator (async PSP callbacks)
  - Orchestrator (lifecycle & decisions)
```

Each level depends **only downward**, never upward.

---

## 5. Component Responsibilities

### 5.1 Payment Root

**Responsibility**

* Owns the payment aggregate and its invariants
* Represents the current state of the payment

**Development hints**

* No SDK calls
* No retries
* No async handling
* All state changes must go through explicit domain methods
* Invalid state transitions must fail fast

---

### 5.2 Payment Router

**Responsibility**

* Assumes the payment request is already valid:

    * Customer
    * Payment method
    * Amount
    * Currency
    * PSP type
* Routes the payment to the correct PSP processor implementation
* Applies only **business routing rules**

**Must NOT**

* Handle customer logic
* Interpret PSP responses
* Manage payment lifecycle

**Development hints**

* If routing logic grows complex, extract it into explicit policies
* Router should remain deterministic and stateless

---

### 5.3 Payment Processor Executor

**Responsibility**

* Executes **blocking PSP API calls**
* PSP-specific implementation

**Must NOT**

* Interpret PSP responses
* Make business decisions
* Handle retries or idempotency

**Development hints**

* Treat PSP SDKs as unreliable
* Keep implementations thin and mechanical
* Map PSP SDK models to internal DTOs immediately

---

### 5.4 Payment Processor Compensator

**Responsibility**

* Handles **asynchronous PSP notifications**
* Translates callbacks/webhooks into internal signals
* PSP-agnostic interface

**Must NOT**

* Execute blocking PSP calls
* Modify payment state directly

**Development hints**

* Always assume duplicate and out-of-order events
* Compensator input must be idempotent
* Forward only normalized data to the orchestrator

---

### 5.5 Payment Processor Orchestrator

**Responsibility**

* Owns the **payment lifecycle**
* Interprets PSP responses
* Applies:

    * Business rules
    * Retry logic
    * Idempotency
    * PSP anti-corruption layer (ACL)
* Coordinates executor and compensator
* Emits domain events

**Development hints**

* Orchestrator is the only place allowed to:

    * Change payment status
    * Decide retries
    * Emit final outcomes
* Prefer explicit state transitions over flags
* Avoid “if-else chains” — use state-driven logic

---

## 6. Sync vs Async Handling

### Synchronous Flow

* Router → Orchestrator → Executor
* PSP response returned to orchestrator
* State updated immediately

### Asynchronous Flow

* PSP → Compensator
* Compensator → Orchestrator
* State reconciled based on current payment state

**Both flows must converge on the same payment state model.**

---

## 7. State Management Rules

* Payment state is immutable outside the Payment Root
* No component may “fix” state indirectly
* Reconciliation must be explicit and traceable
* State changes should produce domain events

---

## 8. Error Handling & Retries

* Retries are owned by the orchestrator
* Executors never retry
* Compensators never retry
* Retry decisions must be:

    * Deterministic
    * Idempotent
    * State-aware

---

## 9. Extension Guidelines

When adding a new PSP:

1. Implement a new Executor
2. Implement PSP-specific mapping logic
3. Reuse the existing Orchestrator contract
4. Avoid branching logic in shared code

When adding a new payment operation:

* Extend domain state first
* Then orchestrator logic
* Executor changes should be minimal

---

## 10. Non-Goals

This architecture intentionally does **not** cover:

* UI concerns
* Customer management
* Fraud detection
* Reporting or analytics
* Subscription logic

These concerns must live **outside** the payment processing core.

---

## 11. Final Note

If you feel the need to:

* Access PSP SDKs outside the executor
* Change payment state outside the orchestrator
* Interpret PSP responses in routing logic

**Stop and re-evaluate the design.**

That usually means a boundary has been crossed.

---

If you want next, I can:

* Add **sequence diagrams**
* Convert this into an **ADR**
* Align it line-by-line with your `PaymentEnvelope`
* Define **test strategy per layer**

Just say the word.
