# AI Prompts Log

This log records every prompt given to the AI assistant (Claude Code) during the project, what
was produced, and how the output was reviewed. Prompts are copied verbatim.

| # | Date | Step | Output |
|---|---|---|---|
| 1 | 2026-12-10 | Step 1 — Design | `docs/` design documents + `README.md` |
| 2 | 2026-12-10 | Step 2 — v1 code | Full Spring Boot application (`pom.xml`, `src/main/**`), `api-demo.http`, doc updates |
| 3 | 2026-12-10 | Step 3 — Tests | JUnit 5 + Mockito unit/web tests, Cucumber features and steps, JaCoCo |
| 4 | 2026-12-11 | Step 4 — Refactor | Six refactorings (R1–R6), `docs/refactoring.md`, docs updated to the final code |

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

**My review / changes:** I read through all the design documents before any code was written.
I agreed with the 9-pattern plan and the layered architecture, and committed the design as the
first push. After reading the course brief again, I decided to limit the project to **Part 1
(the monolith) only**. I also set a rule for this log: a prompt is only recorded here when I
explicitly ask for it to be included. Side questions (e.g. "what is a git tag?", "how do I test
the app?") are not logged.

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

**My review / changes:** I accepted the deviation from the design (State methods return the
next status instead of calling a setter). Keeping the status private is the cleaner choice, and
the docs were updated to match. Before tagging, I asked what a git tag is and why it matters,
then had the AI create and push the `v1-initial` tag. I also ran the app myself. Opening
`http://localhost:8080/` showed a Whitelabel 404 page, which is expected: this is a REST API
with no home page, so I used `/api/menu` and the requests in `api-demo.http` to try it.

---

## Entry #3 — Step 3: unit and acceptance tests

**Date:** 2026-12-10
**Tool / model:** Claude Code (Claude Opus 5.5), VS Code extension

**Prompt (verbatim):**

```text
go to step 3 "include this prompt"
```

*(Context: entry #1 planned "write tests" as the step after v1, which was tagged `v1-initial`.)*

**Files produced:**

- `pom.xml`: added Cucumber 7 (`cucumber-java`, `cucumber-spring`,
  `cucumber-junit-platform-engine`), `junit-platform-suite` and the JaCoCo coverage plugin
- `src/test/java/.../TestData.java`: shared fixtures (menu items from the real factory)
- Domain unit tests (10 classes), one or more per design pattern
- Service tests with Mockito: `OrderServiceTest`, `MenuServiceTest`, `PlaceOrderCommandTest`
- Web slice tests: `OrderControllerTest`, `MenuControllerTest` (`@WebMvcTest` + `@MockitoBean`)
- Cucumber: `CucumberTest` (suite runner), `CucumberSpringConfiguration`, `RestaurantApi`
  (scenario-scoped HTTP client), `steps/CommonSteps`, `MenuSteps`, `OrderSteps`, `LifecycleSteps`
- `src/test/resources/features/`: `menu.feature`, `place_order.feature`, `pricing.feature`,
  `order_lifecycle.feature` (31 scenarios)

**Result:** 157 tests, 0 failures, stable over 3 consecutive runs. Line coverage is 98.8 %;
`service` and most `domain` packages are at 100 %.

**Verification done by the AI:** one expected total in a feature file was changed on purpose
(29.00 → 28.00). The suite failed with `expected 28.00 but was 29.0`, which shows the scenarios
really check the values. The change was then reverted.

**Changes to production code made in this step:**

1. **Bug fix:** add-on order was non-deterministic. JSON `addOns` became a `HashSet`, so
   decorators were applied in random order, and the line description changed between runs
   (prices were unaffected). `PlaceOrderCommand.Line` now normalises add-ons into an `EnumSet`.
   Found by the first Cucumber run; a regression test was added.
2. **Removed `OrderNumberGenerator.reset()`** (a test-only hook). Resetting a JVM-wide counter
   while the Cucumber tests' database still holds orders could produce a duplicate order
   number. The singleton test now checks "the next number is one higher" instead.

**My review / changes:** I reviewed the test plan and the results (157 passing). The most
useful outcome was that the Cucumber tests found a real bug in v1: add-ons were applied in a
random order, so the order-line description changed between runs. I agreed with the fix (an
`EnumSet` for a fixed order) and the regression test. I also agreed with removing the
test-only `reset()` from the Singleton. The deliberate-failure check (changing 29.00 to 28.00)
convinced me the acceptance tests really check the values. I approved the commit and the
`v1-tested` tag as the starting point for the refactor.

---

## Entry #4 — Step 4: refactor and document before/after

**Date:** 2026-12-11
**Tool / model:** Claude Code (Claude Opus 5.5), VS Code extension

**Prompt (verbatim):**

```text
go to step 4 include this prompt
```

*(Context: entry #1 planned "refactor and document before/after" as the last step. The starting
point was the tested v1, tag `v1-tested`.)*

**What the AI did:**

1. Reviewed v1 for correctness, duplication, misplaced responsibilities and performance, and
   picked six refactorings (R1–R6).
2. Measured the baseline for R6 before changing anything: listing 3 orders ran 4 SQL statements.
3. Applied the refactorings while keeping the 157 existing tests green, then added 14 tests that
   prove each improvement.
4. Re-measured (1 SQL statement), and re-ran the full API smoke test: same totals, status codes
   and messages as v1.
5. Updated the docs so they describe the final code.

**Refactorings** (details in [refactoring.md](refactoring.md)):

| # | Change |
|---|---|
| R1 | `AfterCommitEventPublisher`: notifications are sent only after the DB commit |
| R2 | `domain/Money`: the one money rounding rule |
| R3 | `PercentageDiscountPricing`: Template Method for the 3 discount strategies (10th pattern) |
| R4 | `BusinessRuleException` / `InvalidMenuItemException`: no more blanket `IllegalArgumentException` → 400 |
| R5 | `MenuItem.toOrderItem()`: ordering rules moved from `OrderService` into the menu item |
| R6 | LAZY collections + `@EntityGraph`: listing orders goes from N + 1 queries to 1 |

**New tests:** `MoneyTest`, `MenuItemTest`, `AfterCommitEventPublisherTest` (real Spring
transactions: commit / rollback / no transaction), `JpaOrderRepositoryTest` (`@DataJpaTest`,
counts SQL statements with Hibernate statistics).

**Result:** 171 tests, 0 failures; line coverage 99.0 %; 10 design patterns.

**Docs updated:** `refactoring.md` (new), `design-patterns.md` (now links each pattern to its
file and tests), `architecture.md` (§4 final request-to-response flow, package tree, testing),
`uml/class-diagram.md`, `uml/sequence-place-order.md`, `README.md`.

**Corrections the AI made to its own output during this step:**

- The first draft of `refactoring.md` claimed the rounding rule was copied "six" times. A check
  against `v1-tested` found 3 copies in 2 classes, and the text was corrected.
- The first draft of the sequence diagram showed the commit happening after the controller
  received the order. It was corrected: Spring commits, and runs `afterCommit()`, before the
  service call returns.

**My review / changes:** I reviewed the six refactorings and the before/after summary. I agree
that R1 (notifications only after commit) is the most important, because it fixes a real
correctness problem rather than just tidying code. R6 was backed by measurements (4 queries →
1) and a test that guards against regression. All 157 original tests still passing was my
evidence that behaviour did not change. I approved the commit and the `v2-refactored` tag.
Afterwards I asked for the remaining references to Part 2 to be removed from the docs, because
my submission covers Part 1 only.
