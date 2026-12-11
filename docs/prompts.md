# AI Prompts Log

This log records every prompt given to the AI assistant (Claude Code) during the project, what
was produced, and how the output was reviewed. Prompts are copied verbatim.

| # | Date | Step | Output |
|---|---|---|---|
| 1 | 2026-12-10 | Step 1 — Design | `docs/` design documents + `README.md` |
| 2 | 2026-12-10 | Step 2 — v1 code | Full Spring Boot application (`pom.xml`, `src/main/**`), `api-demo.http`, doc updates |

---

## Entry #1 — Step 1: design documents (no code)

**Date:** 2026-12-10
**Tool / model:** Claude Code (Claude Opus 5.5), VS Code extension

**Prompt (verbatim):**

```text
I'm doing a university final project. You'll be my implementation partner, but I must
understand every line, so explain your decisions as you go.

PROJECT: Part 1 — a MONOLITHIC "Restaurant Order Manager" (one deployable app).
Stack: Java 21, Spring Boot 3, Maven, Spring Data JPA + H2, JUnit 5, Mockito, Cucumber.

HARD REQUIREMENTS:
- At least 7 design patterns, written as explicit, identifiable classes/interfaces in MY code
  (don't rely on Spring doing it implicitly). Candidates: Builder for orders, Decorator for
  item add-ons, State for order lifecycle, Observer for status notifications, Strategy for
  pricing/discounts, Factory for menu items, Repository, Facade (OrderService), Singleton.
- Unit tests (JUnit 5 + Mockito) AND acceptance tests (Cucumber .feature files).
- Docs: context & requirements, use cases, architecture, UML (Mermaid: class, sequence,
  use-case, state diagrams), design-pattern justification, refactoring summary, prompts log.

STEP 1 — DESIGN ONLY, NO CODE YET. Create these files:
1. docs/context-requirements.md – problem, users, functional + non-functional requirements
2. docs/use-cases.md – 6–8 use cases (actor, preconditions, main flow, alternatives)
3. docs/architecture.md – layered architecture (controller → service → domain → repository),
   package structure, request-to-response flow
4. docs/uml/*.md – Mermaid class diagram, sequence diagram for "place order",
   state diagram for order lifecycle, use-case diagram
5. docs/design-patterns.md – table: pattern | package/class | why it fits
6. docs/prompts.md – log this prompt as entry #1
7. README.md – project overview + planned package structure

Stop after Step 1 and wait for my review. Later steps will be: generate v1 code
(I'll git tag v1-initial), write tests, then refactor and document before/after.
```

**Files produced:**

- `docs/context-requirements.md`
- `docs/use-cases.md`
- `docs/architecture.md`
- `docs/uml/class-diagram.md`, `docs/uml/sequence-place-order.md`,
  `docs/uml/state-diagram.md`, `docs/uml/use-case-diagram.md`
- `docs/design-patterns.md`
- `docs/prompts.md` (this file)
- `README.md`

**Key decisions proposed by the AI (to be reviewed by me):**

- 9 patterns (two more than the required 7): Builder, Factory Method, Singleton, Decorator,
  Facade, State, Strategy, Observer, Repository.
- Domain-owned repository interfaces with JPA adapters, so the Repository pattern is explicit.
- One REST endpoint per state transition (`/start-preparing`, `/mark-ready`, `/serve`, `/cancel`).
- Order lines store a price snapshot computed by the decorators.
- Pricing strategies: STANDARD, HAPPY_HOUR (20 % off drinks), LOYALTY (10 %), BULK (15 % at ≥ 100).

**My review / changes:** _(to fill in after review)_

---

## Entry #2 — Step 2: generate v1 code

**Date:** 2026-12-10
**Tool / model:** Claude Code (Claude Opus 5.5), VS Code extension

**Prompt (verbatim):**

```text
go for step 2 "include this prompt"
```

*(Context: this continued the Step 1 plan in entry #1, "generate v1 code (I'll git tag
v1-initial)", after I had reviewed the design documents.)*

**Files produced:**

- `pom.xml`: Spring Boot 3.5.8, Java 21, Web, Validation, Data JPA, H2, starter-test
- `src/main/resources/application.yml`: H2 in-memory, `create-drop`, `open-in-view: false`
- `src/main/java/com/restaurant/ordermanager/**`, 68 source files across these layers:
  - `api`: controllers, DTO records, `GlobalExceptionHandler`
  - `service`: `OrderService` «Facade», `MenuService`, `PlaceOrderCommand`
  - `domain`: menu «Factory», order «Builder» and «Singleton», state «State», addon «Decorator»,
    pricing «Strategy», notification «Observer», repository interfaces «Repository», exceptions
  - `persistence`: JPA adapters
  - `config`: sample menu loader
- `api-demo.http`: clickable demo requests covering every use case
- `.gitignore`

**Verification done by the AI:** the project compiled, the app started, and the API was
exercised with curl. Checked results:

- Happy-hour order totals 30.00 / 1.00 / 29.00.
- Bulk order totals 110.00 / 16.50 / 93.50.
- Loyalty order totals 6.75 / 0.68 / 6.07.
- Full lifecycle PLACED → PREPARING → READY → SERVED.
- 409 responses for serve-while-PLACED and cancel-after-SERVED.
- 400 responses for cheese on a drink, invalid body, unknown enum, unavailable item.
- 404 for an unknown menu item.
- Notifications recorded, plus audit and kitchen log lines.

**Deviations from the Step 1 design (docs updated to match):**

- State methods return the next `OrderStatus` instead of calling a package-private
  `order.changeStatus()`. The states are in a sub-package, so package-private access would not
  work, and a public setter would let callers bypass the rules.
- Added `PlaceOrderCommand`, so `OrderService` does not depend on the API-layer DTO.
- Added `ResourceNotFoundException` as a shared base class, giving one 404 handler.
- Added `AvailabilityRequest` DTO.

**My review / changes:** _(to fill in after review)_
