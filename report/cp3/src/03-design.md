# SYSTEM ARCHITECTURE, ANALYSIS, DESIGN AND IMPLEMENTATION

## Chapter Overview

This chapter describes how the team developed OmniPlant and what it designed, not only what the system does. It covers the development process and project management, the architecture and technology stack, the requirements and actor model, the end-to-end business process, the data model, the behavioural design (document state machines, transaction sequences and core calculations), the main design decisions and their trade-offs, security, the frontend interaction design and the test strategy. The technical depth follows the Capstone Project 2 report and does not go into source code.

## Development Approach and Project Management

### Collaboration, Version Control and Continuous Integration

The frontend and backend worked to an API contract in five steps: (1) business proposal — the frontend described the flow and screens of a phase together with its questions; (2) API contract — the backend answered each question and fixed the endpoints, request and response data and error codes, exported as OpenAPI; (3) implementation — the backend implemented the contract with unit and integration tests, and every database schema change went through a numbered migration; (4) integration — the frontend wired the contract, and any mismatch was recorded and resolved in writing rather than silently patched; (5) QA and acceptance — the frontend ran test cases on the interface with the demonstration data, defects were reported with a trace identifier so that the backend could find them in its logs, and fixes were developed on a separate branch and re-verified with the same scenario before merging.

The backend uses Git feature branches merged into the main branch, with the phase code in every commit message. GitHub Actions builds the backend and runs the unit and integration tests (PostgreSQL 16 in a container) on every push and pull request; a run takes about four to five minutes. Since CI was introduced there have been ten runs: eight passed, and the two failures were caused by an integration test that depended on the order in which test classes ran. That order differs on Linux and Windows, so CI caught a defect that the developers' Windows machines did not show; after the fix, every run has passed.

![Latest CI run on the main branch (all steps successful, 4 min 1 s)](docs/reports/evidence/2026-11-30/ci/ci-run-46275894256.png){width=15}

Frontend changes use issue branches and pull requests. For example, a correction to the inventory status filter was developed on its own issue branch and merged through a pull request after the inventory tests and the TypeScript check had passed. No hosted CI run is recorded for the frontend.

### Risk Management

Table: Project risks, mitigation and outcome
| Risk | Impact | Mitigation | Outcome |
|---|---|---|---|
| Scope expands (every ERP module can be made very deep) | Delay; half-finished modules | Ten business phases fixed at the start of the project, each with an explicit "not in scope" list; out-of-scope work recorded as deferred items | Inventory valuation, supplier payables and e-invoicing deferred on purpose (1.4.2) |
| Frontend and backend interpret the API contract differently | Screens call the wrong API; defects appear only at integration | Contract agreed in writing and as OpenAPI; API guide updated with each code change; questions answered in writing | 29 of 30 test cases passed in the first acceptance round; the server defects found during acceptance were fixed and re-verified |
| Decimal and money rounding errors | Partial invoices do not add up to the order; cost differs from hand calculation | Quantities stored as `NUMERIC(19,6)`; invoice and payment amounts in whole dong, rounded half-up cumulatively per order line; cost amounts rounded half-up to six decimal places, once per amount | TC-16: two invoices for 4 and 3 units total VND 6,300,000 = 7 × 900,000; WO-0001 cost matches the hand calculation to the two decimals shown |
| Concurrent edits to the same document; users resubmit when the network fails | Overwritten data; duplicate documents or stock movements | Version check on every update; row lock when posting; duplicate-submission key stored on the document | TC-04: two submissions with the same key created one purchase order; two concurrent close requests: one succeeds, one is refused |
| Database schema changes after demo data exists | Data loss or inconsistent environments | Schema changed only by new migrations, never by editing old ones; tests run every migration on a real database | All 101 migrations replay from scratch |
| Defects that appear only with real data or another environment | Late test failures | CI on Linux; a fixed demonstration dataset; each defect re-run with the same scenario before and after the fix | CI caught the test-order defect; the multi-level MRP defect was reproduced on the version before the fix (the run was refused) and verified on the corrected version (the run completed), see 4.5 |
| Schedule pressure at the end of the term | Too little time for acceptance and the report | Work split into ten small phases, backend built first; contract fixed per phase so integration could start early; defects tracked as GitHub Issues | Backend phases finished early, leaving time for integration, acceptance and demo data |

### Project Tools

Table: Project tools
| Purpose | Tools |
|---|---|
| Source control, review, CI | Git, GitHub, GitHub Actions |
| Backend | Java 17, Spring Boot 3.5, Maven, PostgreSQL 16, Redis 7, Flyway, Testcontainers, JaCoCo, springdoc OpenAPI |
| Frontend | Next.js, React, TypeScript, TanStack Query, next-intl, Vitest |
| Environments | Docker and Docker Compose; Mailpit for checking activation emails locally; frontend hosted on Vercel, backend hosted on Render |
| Design and diagrams | draw.io, Mermaid, DBML |

## System Architecture

### Architectural Style

OmniPlant keeps the modular monolith of Capstone Project 2: one Spring Boot application and one PostgreSQL database, divided into business modules with clear boundaries. A module calls another module through that module's lookup service and does not read its tables directly. New or extended modules in Capstone Project 3 are Purchasing and incoming QC, Delivery, Billing, Production costing, Data import and Capacity.

![System architecture and business modules](docs/reports/diagrams/*-system-architecture.png){width=16}

Arrows between modules show the direction of calls through lookup services: sales feeds demand to planning; planning reads BOMs, availability and open purchase and work orders; purchasing and production post stock movements to inventory; delivery and billing read sales orders through the delivery module; costing reads standard prices from the costing module. The boundaries are kept by convention and review. The one deliberate exception is the group of authentication, user and access-control modules, which read each other's user and role data directly, because signing in and resetting a password must update the user record.

The frontend is a Next.js App Router application hosted on Vercel. It rewrites `/api/backend` requests to the backend service, queries plant-scoped server state with TanStack Query, uses the authentication and plant context to decide which screens and actions are available, and refreshes related views after each write. English and Vietnamese texts are provided through next-intl.

### Technology Stack

Table: Technology stack
| Layer | Technology (version) | Role |
|---|---|---|
| Backend runtime | Java 17 (compiled for Java 17 and run on an Eclipse Temurin 17 runtime in the Docker image deployed on Render and in CI; local test runs also used JDK 21), Spring Boot 3.5.16 [27] | REST API, transactions, scheduling |
| Security | Spring Security, JSON Web Token [37] | Authentication, role and scope authorisation |
| Persistence | PostgreSQL 16 [28], Spring Data JPA / Hibernate, Flyway [30] | Relational data, versioned schema migrations |
| Cache and sessions | Redis 7 [29] | Token revocation, sessions, rate-limit counters |
| API documentation | springdoc OpenAPI | Contract export for the frontend |
| Backend testing | JUnit 5, Mockito, Testcontainers, JaCoCo | Unit and integration tests, coverage |
| Frontend | Next.js 16.2.10, React 19.2.4 [31] | Routing, rendering, document screens |
| Frontend data and i18n | TanStack Query 5.101.2 [32], next-intl 4.13.1, TypeScript 5.x | Server state, caching, English/Vietnamese |
| Frontend testing | Vitest 4.1.10 | Unit, adapter and interaction tests |
| Environments | Docker Compose, Vercel, Render | Local services, hosted frontend, hosted backend (Docker) |

## Requirements Analysis and Actor Model

### Business Roles

The demonstration factory uses eight business roles plus a system administrator. These roles are a configuration of the dynamic RBAC model (roles, permissions and organisational scopes are data), not eight roles fixed in code.

Table: Business roles, responsibilities and restrictions
| Role | Responsibilities | Does not |
|---|---|---|
| Plant Director | Reads the business modules (not the audit log or user administration); approves over-BOM material requests and finished-goods receipts; finalises the cost of a work order once a cost preview has been calculated, and closes it | Create sales, purchase or stock documents |
| Production Planner | Maintains BOMs and routings; runs MRP; converts MAKE proposals; creates work orders; reviews capacity | Convert BUY proposals into purchase orders; approve or inspect |
| Purchasing Officer | Maintains suppliers and purchase orders; converts BUY proposals into draft purchase orders (purchase requisitions also exist in the system but are not part of the evaluated flow) | Post goods receipts; decide QC |
| Storekeeper | Creates and posts goods receipts; issues and returns material; creates production receipts; transfers stock; creates and posts deliveries | Decide QC; approve receipts or over-BOM requests |
| Sales Officer | Maintains customers, sales orders and prices; creates and posts invoices and customer payments | Post deliveries; see purchase prices |
| Production Supervisor | Runs work orders: reservation, release, material issue, approval of over-BOM material requests, output, finished-goods receipt approval, cost calculation and close | Decide QC; manage sales or purchasing |
| Production Worker | Reads work orders and reports operation output and time | Approve anything or issue above the BOM |
| QC Inspector | Inspects purchased and finished goods; decides accepted, rejected and pending quantities | Post receipts or approve them |
| System Administrator | Manages users, roles, permissions, scopes and assignments; imports master data; reads the audit log | Perform business transactions in the demo setup |

Separation of duties [16] is enforced at two levels. First, the system blocks one case outright: the person who requested an issue above the BOM cannot approve that request without a dedicated override permission, and no business role holds that permission. Second, the remaining separations come from role configuration: only the QC Inspector decides incoming inspection; the Storekeeper creates finished-goods receipts and the Plant Director or Production Supervisor approves them; the Worker only reports output. The Production Supervisor holds both the create and approve rights for production receipts, so for that role "the creator does not approve" is a procedural rule, not a system check (see 4.11).

### Use Case Model

The use case diagram below shows the nine actors outside the system boundary and their main use cases inside it. A solid line means the actor takes part in the use case; a dashed arrow marked «include» means the base use case always performs the included one, and a dashed arrow marked «extend» means the extending use case is added to the base use case only under a condition (here, issuing material above the BOM quantity).

![UML use case diagram of OmniPlant](docs/reports/diagrams/uml-use-case.png){width=16}

The three most important use cases are specified below using the structure of ISO/IEC/IEEE 29148 [33].

Table: Use case UC-1 — Post a goods receipt and record incoming QC
| Field | Content |
|---|---|
| Actors | Storekeeper (receives), QC Inspector (decides) |
| Goal | Purchased goods become usable only after quality acceptance |
| Preconditions | The purchase order is CONFIRMED or PARTIALLY_RECEIVED and has an open quantity |
| Main flow | 1. The storekeeper creates a DRAFT goods receipt for the purchase order and enters the received quantity per open line (optional lot code and expiry). 2. The storekeeper posts the receipt. 3. The system records the stock on HOLD, updates the received quantity of each purchase order line and moves the order to PARTIALLY_RECEIVED or FULLY_RECEIVED. 4. The line appears in the QC inspector's queue with its pending quantity. 5. The QC inspector records accepted and rejected quantities, with a reason for the rejected part. 6. The system moves the accepted part to an AVAILABLE child lot and the rejected part to a REJECTED child lot; MRP and material issue see only the accepted part |
| Alternative flows | A1 Partial receipt: the rest stays open for a later receipt. A2 Inspection in several passes: part of the line stays pending. A3 A DRAFT receipt is cancelled without stock effect. A4 A POSTED receipt with no QC decision yet is reversed by a user with purchase-order rights; the system writes a reversing movement and reopens the purchase quantity |
| Exceptions | E1 Received quantity above the open quantity is refused. E2 Accepted plus rejected above the pending quantity is refused. E3 The document changed since it was opened: refused, the user reloads. E4 The same request sent twice with the same key returns the first result. E5 A user without permission is refused (403) |
| Postconditions | One receipt movement per line in the stock ledger; each quality decision is kept as an immutable record |
| Requirements / tests | FR-05, FR-06, NFR-02, NFR-03 · TC-06, TC-07 |

Table: Use case UC-2 — Deliver and invoice a sales order
| Field | Content |
|---|---|
| Actors | Storekeeper (delivers), Sales Officer (invoices and records payment) |
| Goal | Deliver, bill and collect a confirmed order in parts while keeping the four progress figures consistent |
| Preconditions | The sales order is confirmed and priced; finished goods are AVAILABLE |
| Main flow | 1. The storekeeper creates a DRAFT delivery, picking AVAILABLE source lots (the order's own reservations first) and quantities up to what remains to deliver. 2. The storekeeper posts it; stock is issued. 3. The sales officer creates an invoice from posted delivery lines, up to the delivered and not yet invoiced quantity; the system computes each amount from the locked order price. 4. The sales officer posts the invoice; it becomes a receivable. 5. The sales officer records a customer payment, allocates it to one or more posted invoices up to their outstanding balances, and posts it. 6. The order shows four separate figures: QC-accepted output, delivered, invoiced and paid |
| Alternative flows | A1 Several partial deliveries and invoices for one order. A2 One payment settles several invoices. A3 A DRAFT delivery, invoice or payment is cancelled with a reason, releasing its claim |
| Exceptions | E1 Delivery above the remaining quantity, or from a HOLD, REJECTED or expired lot, is refused. E2 Invoice quantity above the delivered-not-invoiced quantity is refused. E3 Allocation above the outstanding balance is refused. E4 Version conflicts and duplicate submissions as in UC-1 |
| Postconditions | The sum of partial invoice amounts equals the amount of invoicing the total quantity at once |
| Requirements / tests | FR-12, FR-13, FR-14 · TC-14 – TC-18 |

Table: Use case UC-3 — Close a work order with its production cost
| Field | Content |
|---|---|
| Actors | Production Supervisor (calculates the cost preview, finalises and closes) or Plant Director (finalises and closes after a preview has been calculated) |
| Goal | Close a finished work order with an explained cost and no loose ends |
| Preconditions | Production is complete; the user holds the close right and a cost-view right on the plant |
| Main flow | 1. The user opens the close checklist (11 checks covering operations, issues, material, reservations, receipts, QC, cost baseline, cost data, valuation and preview; the valuation check is explained in Section 3.7.3). 2. The user runs a cost calculation; the system computes planned and actual material, labour and overhead from the baseline frozen at release and saves a preview. 3. When every check passes, the user finalises with a reason. 4. The system recalculates on the server, locks the work order, records the final cost and closes the work order in one transaction |
| Alternative flows | A1 The user corrects data and runs a new preview before finalising |
| Exceptions | E1 A check fails (e.g. output still waiting for QC): closing is refused with the failing checks. E2 Source data changed after the preview: refused as stale; the user recalculates. E3 Version conflict or two concurrent close requests: one succeeds, the other is refused |
| Postconditions | The work order can no longer change; the final cost snapshot is immutable |
| Requirements / tests | FR-15 · TC-19, TC-20, TC-28 |

### Functional Requirements

Requirements follow ISO/IEC/IEEE 29148 [33]. "Must" requirements form the pass criterion of the evaluation (Section 3.12); "Should" requirements are delivered but do not block acceptance. Every requirement is verified by at least one test case.

Table: Functional requirements
| ID | Requirement | Priority | Objective | Primary role | Verified by |
|---|---|---|---|---|---|
| FR-01 | The system shall let a sales officer create, price and confirm a sales order with a customer, lines and due dates. | Must | O5 | Sales Officer | TC-01, TC-30 |
| FR-02 | The system shall reserve available finished goods for a confirmed sales order and release the reservation on request. | Must | O5 | Sales Officer, Storekeeper | TC-02 |
| FR-03 | The system shall run MRP on confirmed demand, exploding multi-level BOMs with scrap, adding the safety-stock target once per item and warehouse, counting open purchase and work orders as scheduled supply, and excluding HOLD, REJECTED and expired stock. | Must | O1, O2 | Production Planner | TC-03, TC-05, TC-25 |
| FR-04 | The system shall convert MAKE proposals into draft work orders and BUY proposals into draft purchase orders, allow partial conversion, and never create a duplicate for the same request. | Must | O1 | Production Planner, Purchasing Officer | TC-04 |
| FR-05 | The system shall manage the purchase order life cycle: confirm, receive in parts, and close the open remainder with a reason. | Must | O1 | Purchasing Officer, Storekeeper | TC-05, TC-06 |
| FR-06 | The system shall post goods receipts into HOLD and record incoming QC by quantity, in several passes, splitting accepted and rejected child lots with a reason. | Must | O2 | Storekeeper, QC Inspector | TC-06, TC-07 |
| FR-07 | The system shall compute work-center load from shifts and calendars, preview it before release, allow manual schedule adjustment and warn about overload. | Should | O3 | Production Planner | TC-08, TC-09 |
| FR-08 | The system shall release a work order only when 100% of its material is reserved from available stock. | Must | O2 | Production Supervisor | TC-10 |
| FR-09 | The system shall issue material by lot and require approval for an issue above the BOM quantity; a requester cannot approve their own request without a dedicated override right. | Must | O2, O7 | Storekeeper, Production Supervisor | TC-10 |
| FR-10 | The system shall record output per operation (good, scrap, rework and time), track WIP, and return unused material to its original source. | Must | O4 | Production Worker | TC-11 |
| FR-11 | The system shall create a production receipt from reported good output, approve it into HOLD, and record finished-goods QC in several passes. | Must | O2 | Storekeeper, Plant Director, QC Inspector | TC-12, TC-13 |
| FR-12 | The system shall deliver a sales order in parts from available stock, never above the quantity remaining to deliver. | Must | O5 | Storekeeper | TC-14, TC-15 |
| FR-13 | The system shall invoice delivered quantities only, computing amounts from the locked order price so that partial invoices add up to the single-invoice amount. | Must | O5 | Sales Officer | TC-16 |
| FR-14 | The system shall record customer payments in parts, allow one payment to settle several invoices and refuse allocations above the outstanding balance. | Must | O5 | Sales Officer | TC-17, TC-18 |
| FR-15 | The system shall freeze standard costs and hourly rates at release, compute actual cost and variance by material, labour and overhead, and close a work order only after its checklist passes. | Must | O6 | Production Supervisor, Plant Director | TC-19, TC-20, TC-28 |
| FR-16 | The system shall import master data from Excel templates, validating the whole file before writing it in one transaction. | Should | O7 | System Administrator | TC-21 |
| FR-17 | The system shall create user accounts that are activated with an emailed code and let users change their password. | Should | O7 | System Administrator | TC-22 |
| FR-18 | The system shall authorise every operation by role permission and plant scope on the server. | Must | O7 | All | TC-24; API permission matrix |
| FR-19 | The system shall record an append-only audit entry for sensitive operations. | Should | O7 | System Administrator | TC-26 |
| FR-20 | The system shall trace a delivered lot back to its production receipt, work order, issued material lots and purchase receipt, and forward again. | Must | O4 | Plant Director, QC Inspector | TC-23 |

Items explicitly not in this release (Won't) are listed in Section 1.4.2.

### Non-functional Requirements

Quality characteristics follow ISO/IEC 25010:2023, whose product quality model has nine characteristics [34]. Targets were agreed before the final measurements: the server targets by the backend owner and the screen-load targets by the frontend owner.

Table: Non-functional requirements
| ID | Characteristic | Requirement | Measurable target | Verified in |
|---|---|---|---|---|
| NFR-01 | Security | Every API call except the public authentication endpoints (sign-in, token refresh, password reset and first-time activation with an emailed code) needs a valid token; actions outside the role's permissions are refused on the server even when the UI is bypassed; refresh tokens rotate and a reused old token is detected | Every unauthorised call in the tested 8-role matrix returns 403 | 4.7; TC-24, TC-27 |
| NFR-02 | Reliability (integrity) | Resubmitting the same command with the same key creates no second document or stock movement; an update on an old version is refused | 0 duplicate documents; stale updates return 409 | TC-04; integration tests |
| NFR-03 | Functional correctness | One availability rule: HOLD, REJECTED and expired lots and goods awaiting QC are never available to MRP, reservation, issue or delivery | The same lot is excluded everywhere it is checked | TC-25; API regression |
| NFR-04 | Performance efficiency | Response time for one user on the demonstration dataset | Server (median): MRP ≤ 1 s on the demo data and ≤ 10 s at 1,000 items; read APIs ≤ 300 ms; delivery posting ≤ 500 ms. Screens (median of 10, no timeouts): sales order detail ≤ 1,000 ms; work order list ≤ 2,500 ms; MRP run detail ≤ 3,000 ms | 4.7; TC-29 |
| NFR-05 | Interaction capability | English and Vietnamese; desktop and tablet; entered data kept after an error | Create and edit controls reachable in desktop English and tablet Vietnamese; values kept after a validation error or version conflict | TC-30 |
| NFR-06 | Accountability | The audit trail and the stock movement ledger are append-only | Audit rows cannot be updated or deleted (database trigger); stock corrections use reversing movements (application rule) | TC-26 |
| NFR-07 | Maintainability | Module boundaries; schema managed by migrations; automated tests in CI | CI green on the main branch; 0 failing tests; line coverage (unit + integration) ≥ 80% | 4.6 |
| NFR-08 | Accuracy | Quantities kept to six decimal places; invoice and payment amounts in whole dong, rounded half-up cumulatively per sales order line; production cost amounts rounded half-up to six decimal places (unit costs and minutes to twelve) and displayed with two | Hand calculations match the system | TC-16, TC-19; 3.7.3 |

## End-to-End Business Process Design

The activity diagram below shows the end-to-end process with one swimlane per business role, from a confirmed sales order to payment and work-order close. A diamond is a decision, a thick bar splits the flow into parallel branches (fork) or waits for all of them (join), and the bullseye marks the end of the process. The subsections that follow describe each part of the flow.

![Activity diagram with swimlanes of the end-to-end business process](docs/reports/diagrams/uml-activity-swimlane.png){width=16}

### System Setup, Master Data and Data Import

Administrators set up the company, plants and warehouses, roles and scopes, and user accounts; a new user activates the account with an emailed code. Planners and administrators maintain items, units of measure, BOMs, routings, work centers, shifts and calendars, suppliers, customers and standard costs. Excel import validates the whole file first and writes it in one transaction, so a file is never half imported. Item–warehouse settings (safety stock, reorder point, lead time, default supply and output warehouse) define the planning scope.

### Sales Order, Reservation and MRP

A sales order has a customer, prices and due dates; confirming it reserves available finished goods for the order and passes the uncovered part to MRP. MRP applies scrap as `× (1 + rate)`, adds the safety-stock target once per item and warehouse, counts open purchase and work orders as scheduled supply and excludes HOLD, REJECTED and expired stock [7][8]. MAKE proposals become draft work orders and BUY proposals become draft purchase orders, in parts if needed. The formulas are given in Section 3.7.3.

### Procure-to-Stock and Incoming Quality Control

A purchase order has one supplier and one receiving warehouse. After confirmation it can be received in several draft-then-posted receipts; posting puts the stock on HOLD. Inspection decides accepted and rejected quantities in one or more passes, creating AVAILABLE and REJECTED child lots with reasons. The open remainder of an order can be closed with a reason. This follows ISO 9001 controls on externally provided products and nonconforming outputs [10].

### Routing, Capacity and Scheduling

Load is computed from the working hours of shifts and calendars, net of breaks and non-working days. Planners preview the schedule before release; overload is a warning, and planners adjust operation times manually. There is no automatic optimisation [8].

### Work Order Execution and WIP

A work order is released only when 100% of its material is reserved. Material is issued by lot (first expired, first out); a supplemental issue above the BOM waits for approval. Operators report good, scrap and rework quantities and time per operation, WIP is tracked, and unused material is returned to its original source. Execution is recorded manually, without MES [9].

### Production Receipt and Finished-Goods QC

A production receipt is created from reported good output, never above it; approval puts the stock on HOLD; inspection may take several passes. Only AVAILABLE stock can be delivered or used further, and lot ancestry is kept for tracing [10].

### Delivery, Invoicing and Customer Payment

Deliveries take AVAILABLE stock allocated to the order, in parts. Invoices follow delivered quantities; customer payments are recorded in parts and one payment can settle several invoices. Production, delivery, billing and collection are four separate progress figures. Invoices are internal commercial records, not statutory e-invoices [13].

### Production Costing, Variance and Work Order Close

Standard prices and hourly rates are frozen at release. Actual material is the consumed quantity valued at the frozen standard price; labour and overhead are recorded time valued at the frozen hourly rates; the variance is actual minus planned [12]. The close checklist reconciles quantities, WIP, scrap and rework and unused material before the order can close; closing does not wait for the customer's payment. This is management costing [11]: the value allocated to stock still on hand and to deliveries when cost is finalised is a management allocation, not an inventory balance or an accounting cost of sales (Section 4.10.3).

## Database Design

### Data Modeling Principles

The database follows the Capstone Project 2 principles: PostgreSQL is the single source of truth; every schema change is a numbered Flyway migration (101 migrations at the time of writing) and old migrations are never edited; primary keys are UUIDs; quantities are `NUMERIC(19,6)`; business documents carry a status, audit fields and an optimistic-locking version; nothing is hard-deleted — documents are cancelled or reversed; the stock movement table is an append-only ledger and stock balances are a projection of it. The module ERDs in this section are drawn from the actual database schema but show only the main tables of each module; for each table they list the keys, the document number, the status and the main quantity, price or amount columns, and count the remaining columns in the last row. Supporting tables that are not drawn are named under each figure.

![Conceptual domain model of the main business entities](docs/reports/diagrams/*-domain-model.png){width=16}

The domain model shows three chains that carry the Capstone Project 3 contributions: the commercial chain sales order line → delivery line → invoice line → payment allocation; the quality chain goods receipt line or production receipt → quality decision → child lots; and the cost chain work order → cost baseline frozen at release → cost run.

### Administration and Integration

![ERD of the System Administration and Integration module (main tables)](docs/erd/png/main-01-administration.png){width=15}

Users, organisation (company, plant, warehouse), roles, permissions, access scopes and their assignments, the audit trail with its transactional outbox, password-setup challenges for emailed codes, and Excel import profiles, runs and rows. Not drawn: access_scope_resources, user_roles, audit_log_changes, audit_log_entities, audit_outbox, password_challenges, import_profiles, import_runs and import_rows.

### Product and Production Master Data

![ERD of the Product and Production Master Data module (main tables)](docs/erd/png/main-02-master-data.png){width=15}

Units of measure, items, BOM headers and lines, routings and operations (with predecessors), work centers, shifts with breaks, work calendars with weekly shifts and exceptions, and item standard costs. Not drawn: routing_operation_predecessors, shifts, shift_breaks, work_calendars, work_calendar_weekly_shifts and work_calendar_exceptions.

### Sales and Planning

![ERD of the Sales and Planning module (main tables)](docs/erd/png/main-03-sales-planning.png){width=15}

Customers, sales orders and lines with price events, planning demand, MRP runs with their demand, requirement lines and pending-QC sources, supply suggestions and their conversions into documents. Not drawn: sales_order_price_events, commercial_idempotency_records, mrp_run_demands, mrp_pending_qc_sources and supply_suggestion_conversions.

### Purchasing and Incoming Quality (new)

![ERD of the Purchasing and Incoming Quality module (main tables)](docs/erd/png/main-04-purchasing.png){width=15}

Suppliers and item–supplier links, purchase requisitions, purchase orders and lines, goods receipts and lines, and purchase quality decisions; each decision records accepted and rejected quantities with the child lots and stock movements it created. Not drawn: item_suppliers, purchase_requisitions, purchase_requisition_lines and purchasing_idempotency_records.

### Inventory and Warehouse

![ERD of the Inventory and Warehouse module (main tables)](docs/erd/png/main-05-inventory.png){width=13}

Lots (with parent lots and expiry), serial numbers, item–warehouse settings, stock balances, the stock movement ledger and stock transfers. Not drawn: serial_numbers, stock_transfers and stock_transfer_lines.

### Manufacturing Execution and Quality

![ERD of the Manufacturing Execution and Quality module, part 1: work order and material (main tables)](docs/erd/png/main-06a-work-order-material.png){width=15}

![ERD of the Manufacturing Execution and Quality module, part 2: output and quality (main tables)](docs/erd/png/main-06b-output-quality.png){width=15}

Work orders with component lines, operations and operation inputs; material reservations, issues and returns; WIP transactions; production executions with consumption; production receipts with contributions; and quality dispositions and decisions on finished goods. The module is drawn in two parts that share the work order: the first covers operations, material reservations, issues and returns, the second production reports, receipts and quality decisions. Not drawn: work_order_component_lines, work_order_operation_inputs, work_order_idempotency_records, wip_transactions, production_execution_consumptions, production_receipt_contributions, quality_dispositions and work_order_demand_allocations.

### Delivery and Billing (new)

![ERD of the Delivery and Billing module (main tables)](docs/erd/png/main-07-delivery-billing.png){width=15}

Deliveries and delivery lines (each line referencing its sales order line, source lot and stock movements), sales invoices and invoice lines (each referencing a delivery line and storing the cumulative billed quantity and amount before it), and customer payments with their invoice allocations.

### Production Costing (new)

![ERD of the Production Costing module (main tables)](docs/erd/png/main-08-costing.png){width=15}

Hourly cost rates per work center (versioned), the cost baseline captured at release with its material and operation lines, cost runs (preview and finalised) with their immutable snapshot, value-only cost adjustments written at finalisation (entries with a money value and no quantity that attach the final cost to the order's finished goods), and the accumulated cost per work order. Not drawn: production_cost_baseline_materials and production_cost_baseline_operations.

### Cross-Module Data Relationships

Table: Cross-module data relationships added in Capstone Project 3
| Relationship chain | Operational use |
|---|---|
| Purchase order line → goods receipt line → purchase quality decision → child lot | Reconcile ordered and received quantities with what was released for use |
| Sales order line → delivery line → invoice line → payment allocation | Reconcile delivered, billed and collected quantities and amounts per order line |
| Work order → material issue and production execution → production receipt → quality decision | Identify the input and output transactions of a work order and trace lots |
| Work order → cost baseline → cost run → cost adjustment | Compare recorded work with frozen standards and trace the result of finalisation |

## Behavioral Design

### Document State Machines

Every transition below was checked against the system's code. Posting documents share one pattern, DRAFT → POSTED → CANCELLED, so that every stock or money effect happens exactly once, at posting; cancelling after posting (goods receipts only) writes a reversing movement instead of deleting history. The quality state of a production receipt, the payment state of an invoice and the expiry of a lot are derived from source data instead of being stored, so they cannot drift from that data.

Table: Document states
| Document | States | Notes |
|---|---|---|
| Sales Order | DRAFT · CONFIRMED · IN_PRODUCTION · PARTIALLY_FULFILLED · FULFILLED · CANCELLED | FULFILLED is driven by QC-accepted output allocated to the order, not by delivery; delivery, billing and collection are separate progress figures |
| Purchase Order | DRAFT · CONFIRMED · PARTIALLY_RECEIVED · FULLY_RECEIVED · CLOSED · CANCELLED | Reversing a receipt moves the status back; CLOSED only when an open quantity remains |
| Goods Receipt, Delivery, Sales Invoice, Customer Payment | DRAFT · POSTED · CANCELLED | Only a goods receipt can be cancelled after posting (reversal, before any QC decision) |
| Work Order | DRAFT · PLANNED · BLOCKED · RELEASED · IN_PROGRESS · COMPLETED · CLOSED · CANCELLED | BLOCKED leads only to RELEASED or CANCELLED; an IN_PROGRESS order cannot be cancelled |
| Material Issue | PENDING_APPROVAL · POSTED · REJECTED · CANCELLED | Issues within the BOM post immediately; POSTED is final |
| Production Receipt | DRAFT · PENDING_APPROVAL · APPROVED · REJECTED · CANCELLED; quality (derived, when APPROVED) NOT_STARTED · PARTIAL · ACCEPTED · REJECTED · MIXED | The creator can withdraw a pending receipt back to DRAFT |
| Inventory Lot | AVAILABLE · HOLD · REJECTED (stored) · EXPIRED (derived) | An AVAILABLE lot past its expiry date is read as EXPIRED and excluded from availability |
| Invoice payment state | UNPAID · PARTIALLY_PAID · PAID · NO_AMOUNT_DUE | Derived from allocations of posted payments |

The diagrams below use UML state machine notation. A filled circle is the initial state and a ringed circle a final state; an arrow is labelled `event [condition] / effect`; a diamond is a choice between transitions; a dashed state is derived when read rather than stored; and a rounded frame that contains other states (a composite state) shows a transition that applies to every state inside it, such as cancelling a work order that has not been released.

![State machine of the Sales Order](docs/reports/diagrams/uml-state-sales-order.png){width=14}

![State machine of the Purchase Order](docs/reports/diagrams/uml-state-purchase-order.png){width=14}

![Shared state machine of posting documents (goods receipt, delivery, sales invoice, customer payment)](docs/reports/diagrams/uml-state-posting-document.png){width=14}

![State machine of the Work Order](docs/reports/diagrams/uml-state-work-order.png){width=14}

![State machine of the Material Issue](docs/reports/diagrams/uml-state-material-issue.png){width=14}

![State machine of the Production Receipt document](docs/reports/diagrams/uml-state-production-receipt.png){width=14}

![Quality state of an approved Production Receipt, derived from its QC decisions](docs/reports/diagrams/uml-state-production-receipt-quality.png){width=14}

![State machine of the Inventory Lot](docs/reports/diagrams/uml-state-inventory-lot.png){width=14}

### Key Transaction Sequences

The three sequences below show the control points of the most important transactions. Solid arrows are requests, numbered in the order they are sent; dashed arrows are responses. The control points are written on the messages: "check permission" is the check of role and plant scope in the service layer, "version" the check of the expected document version, "key" the duplicate-submission key (Idempotency-Key), and "audit entry" the audit record written in the same transaction.

![Sequence 1 — goods receipt on HOLD and incoming QC](docs/reports/diagrams/uml-sequence-goods-receipt.png){width=16}

![Sequence 2 — delivery, invoicing and customer payment](docs/reports/diagrams/uml-sequence-delivery-invoice-payment.png){width=16}

![Sequence 3 — cost calculation and work order close](docs/reports/diagrams/uml-sequence-work-order-close.png){width=16}

In each sequence, permission is checked in the service layer, so calling the API directly cannot bypass it; the version check forces a user who works on an outdated document to reload it; and the duplicate-submission key ensures that pressing the button again, or a network retry, does not create a second document. Closing a work order additionally locks the work order row and re-checks permissions under the lock, so two users cannot close the same order twice.

### Core Calculation Logic

**MRP netting.** The gross requirement of a component is computed from the net requirement of its parent, not from the original demand, and rounded up to six decimal places. The safety-stock target is the larger of safety stock and reorder point and is added only once for each item–warehouse pool in a run. Taking the larger of the two is an OmniPlant design decision: both express a minimum the planner wants to keep, so the run plans up to the stricter one; adding it only to the first demand line of a pool prevents the target from being counted once per order line. Available stock excludes reserved quantities, HOLD, REJECTED and expired lots and goods waiting for incoming QC; open purchase and work orders count as supply [7][8].

```
for each demand line (level 0), then each component line (level n+1):
    target    = first line of pool (item, warehouse) in this run ? max(safetyStock, reorderPoint) : 0
    available = onHand - reserved          (HOLD, REJECTED, expired and pending-QC stock excluded)
    coverage  = max(0, available + openSupply - coverage already used by earlier lines of the pool)
    net       = max(0, gross + target - coverage)
    if item has an ACTIVE BOM and net > 0:
        propose MAKE net
        for each BOM line c: gross(c) = ceil6(net * c.quantityPer * (1 + c.scrapRate))
    else if net > 0:
        propose BUY net, orderDate = dueDate - leadTimeDays
```

Table: MRP netting example (run RUN-59CB48E9, order SO-0001 for 5 tables and 20 chairs)
| Level | Item | Gross | Available | Open supply | Target | Net | Explanation |
|---|---|---:|---:|---:|---:|---:|---|
| 0 | FG-DINING-TABLE | 5 | 0 | 5 | 0 | 0 | Work order WO-0002 for 5 tables is open supply, so the table is not exploded (see the note below the table) |
| 0 | FG-DINING-CHAIR | 20 | 10 | 0 | 0 | 10 | 10 chairs in stock from WO-0001 |
| 1 | SFG-CHAIR-FRAME | 10 | 30 | 0 | 0 | 0 | Gross comes from the chair's net of 10, not from 20 |
| 1 | RM-CHAIR-SEAT | 10 | 90 | 0 | 30 | 0 | 10 + 30 − 90 < 0 |
| 1 | RM-PU-PAINT | 1 | 17 | 0 | 20 | 4 | 10 × 0.1 = 1; 1 + 20 − 17 = 4 |
| 1 | RM-CARTON-BOX | 10 | 45 | 0 | 80 | 45 | 10 + 80 − 45 = 45; the carton is below its stock target |

The open supply of a work order is its planned quantity minus the quantity already received into stock, counted only while the order is RELEASED or IN_PROGRESS. WO-0002 had reported 2 good tables, but none had been received into stock, so all 5 tables count once, as open supply, and none as available stock. When a production receipt is approved, the received quantity leaves open supply and enters stock on HOLD; until QC accepts it, it is reported to the planner as pending QC but not counted as available, so no quantity is counted twice. The run proposed one work order (10 chairs) and two purchases (4 litres of paint and 45 cartons). Scrap rates in the demonstration BOMs are zero, so this example does not show the `(1 + scrap rate)` factor.

**Partial invoice amount.** Money is in whole dong, rounded half-up, cumulatively per sales order line. "Billed before" counts only posted invoices of the same order line, and the price comes from the locked order line, never from the client.

```
for each invoice line on sales order line s (in the order sent):
    qtyBefore    = sum of quantities of POSTED invoice lines of s (plus earlier lines of this invoice on s)
    amountBefore = sum of their amounts
    amount       = round_half_up((qtyBefore + quantity) * s.unitPrice) - amountBefore
```

For example, at a price of 1 dong, three invoices of one third of a unit give 0, 1 and 0 dong, totalling 1 = round(1 × 1) rather than 0 if each part were rounded separately. With whole quantities the effect is invisible: chairs at VND 900,000 invoiced as 4 and then 3 give VND 3,600,000 and VND 2,700,000, total VND 6,300,000 = 7 × 900,000 (TC-16). Because the interface acceptance used whole quantities, the fractional case (three invoices of one third of a unit) is verified by an automated integration test of the backend, which compares the sum of the partial invoices with a single invoice for the whole quantity.

**Production cost and variance.** Actual material uses consumed quantities, not issued quantities; planned minutes are divided by the capacity units of the work center [12]. Intermediate products are kept at full precision (34 significant digits); each amount is rounded once, half-up, to six decimal places, and unit costs and minutes keep twelve. The interface and the tables in this report show two decimals, so a difference computed from two displayed values can differ by VND 0.01 from the displayed variance, which is computed from the unrounded amounts.

```
baseline (frozen at release):
    stdUnitCost(item)       = known standard cost (missing -> MISSING_PRICE, never 0)
    plannedMinutes(op)      = (setupMinutes + runMinutesPerUnit * plannedQty) / capacityUnits
    laborRate, overheadRate = current hourly rates of the work center
actual:
    material = sum(consumedQty * stdUnitCost)
    minutes  = sum of reported durations of the operation
    labor    = minutes * laborRate / 60
    overhead = minutes * overheadRate / 60
variance = actual - planned (material, labor, overhead); unitCost = actual total / good quantity
```

Table: Cost example (work order WO-0001, 10 chairs, finalised run)
| Element | Planned (VND) | Actual (VND) | Variance (VND) | How the actual is computed |
|---|---:|---:|---:|---|
| Material | 5,020,000 | 5,020,000 | 0 | 10 frames × 297,000 + 10 seats × 150,000 + 1 L paint × 150,000 + 10 cartons × 40,000 |
| Labour | 199,791.67 | 850,000 | +650,208.33 | 300 min × (60,000 + 65,000 + 45,000) VND/h ÷ 60 |
| Overhead | 85,347.22 | 325,000 | +239,652.78 | 300 min × (20,000 + 30,000 + 15,000) VND/h ÷ 60 |
| Total | 5,305,138.89 | 6,195,000 | +889,861.11 | Unit cost VND 619,500 per chair |

The planned time of the "Attach seat" operation is about 36.67 minutes (36.666… in the calculation) because the standard time is divided by the three capacity units of its work center, giving planned labour of 36.666… × 60,000 ÷ 60 ≈ VND 36,666.67. Planned and variance amounts in the table are shown to two decimals. The labour variance is large because the demonstration data reports 300 minutes per operation, well above standard; the material variance is zero because material was issued exactly to the BOM and nothing was returned.

**Valuation check at close.** OmniPlant has no inventory valuation ledger, so on finalisation it attaches the final cost directly to the units the work order produced: a value-only cost adjustment, that is, an entry that carries a money value but no quantity, is written for the finished goods still in stock and linked to those already delivered. The system can do this only if it can tell those units apart from other stock of the same item. The valuation check therefore requires that the output warehouse held none of the item when the order was released and that, since then, the item entered or left that warehouse only through this work order, its quality decisions and deliveries. If other stock of the same item is in the same warehouse ("mixed stock"), the check fails and closing is blocked; for this reason, orders whose cost is finalised in the demonstration use an output warehouse of their own.

## Business Rules and State Controls

Table: Business rules and state controls
| Rule | Enforcement | Requirement |
|---|---|---|
| Operational quantities are positive and within the supported precision (six decimals) | Invalid input leaves the record unchanged | FR-04 – FR-06, FR-09, FR-11 – FR-14 |
| HOLD, REJECTED and expired stock and goods awaiting QC are never available | Planning, reservation, issue and delivery apply the same eligibility rule | FR-02, FR-03, FR-06, FR-09, FR-11, FR-12 |
| A receipt cannot exceed the open purchase quantity | Over-receipt is refused; the PO balance is unchanged | FR-05 |
| A purchase order can be confirmed only when every line is priced | Confirmation is refused | FR-05 |
| Release requires 100% of material reserved | A refused release records BLOCKED; release succeeds once material is ready | FR-08 |
| An issue above the BOM needs approval; the requester cannot approve it without an override right | Pending issues have no stock effect; approval re-checks stock | FR-09, FR-18 |
| A production receipt cannot exceed reported good output not yet received | Excess is refused; approved quantity posts to HOLD once | FR-11 |
| Delivery, billing and collection each have their own remaining balance | Amounts above the remaining delivery, billing or payment balance are refused | FR-12 – FR-14 |
| Known prices of a confirmed order are locked | Missing prices can be filled in; existing prices cannot be changed | FR-01, FR-13 |
| A work order closes only after its checklist passes and its cost preview is current | Stale previews and failing checks block finalisation | FR-15 |

## Design Decisions and Trade-offs

Table: Design decisions and trade-offs
| Decision | Alternative considered | Rationale | Consequence |
|---|---|---|---|
| Modular monolith | Microservices | One database transaction for documents that touch several modules; a small team | Module boundaries must be kept by convention and review |
| Freeze standard cost at release | Weighted average per warehouse | No inventory valuation ledger needed; figures stay stable when prices change [11][12] | Not usable as an accounting balance; items without a standard price block closing (MISSING_PRICE) |
| Receive purchased goods on HOLD | Receive straight to AVAILABLE | An incoming quality gate [10] | An extra inspection step before use; MRP flags proposals where purchased goods await QC |
| Inspect by quantity and split child lots | Accept or reject a whole lot | Real workshops often reject part of a lot | One parent lot can have several child lots; parent–child links keep traceability |
| Four independent sales order progress figures | One order status | Produced ≠ delivered ≠ invoiced ≠ paid | The interface must show several figures together |
| Duplicate-submission key stored on the document [17] | Rely on users not pressing twice | Unstable networks on the shop floor | The key never expires; the interface must send a key with each posting command (it is optional for most commands and mandatory for output reporting and costing) |
| Version check on every update | Last write wins | Several people work on the same documents | A user on an outdated version must reload |
| Manual shop-floor recording | MES or PLC integration | ERP Level 4 scope [9] | Accuracy depends on operator entry |
| Append-only stock ledger; corrections by reversing documents | Editable stock movements | Every change to stock can be traced | Cancelling a posted document creates reversing movements |
| Synchronous MRP that stores the whole run | Background job queue | Planners see results immediately; one small plant | 6.0 s per run at 1,000 items (4.7); much larger data should move to background runs |
| Keep form values after a validation error | Clear the form | Users correct the field within the same task | TC-30 checks correction and resubmission |
| Disable saving when a quantity or amount exceeds the displayed quota | Submit and wait for a server refusal | Users see the problem before posting | TC-15 and TC-18 check the delivery and payment forms |
| Show prices only to authorised roles | Show every field to every reader | Operational work proceeds with field-level permissions | Coverage depends on the role matrix (4.7) |
| Confirm before actions that post or change stock | Apply on the first click | Users review the effect of issues, receipts and closing | One extra confirmation step |

## API, Security and Transaction Resilience

As in Capstone Project 2, every response uses one envelope (`code`, `result`, `message`, optional field `errors`), and clients branch on the stable `code`. Authentication uses short-lived JSON Web Tokens [37] with rotating refresh tokens; new accounts are activated with an emailed code; authorisation combines role permissions with plant scope [15]; posting commands accept a duplicate-submission key [17]; updates carry a version; and sensitive operations leave an audit trail.

Table: Security controls
| Security control | Threat addressed | Where enforced |
|---|---|---|
| Short-lived JWT with a unique token id and a revocation list | Reuse of a token after logout | API filter and Redis |
| Rotating refresh tokens with reuse detection; absolute session limit of 30 days | Long-term use of a stolen token | Token service and Redis |
| Temporary lock after repeated failed logins; rate limits per IP and per user | Password guessing, request flooding | Authentication service, request filters |
| The same response for every login and password-reset outcome | Account enumeration | Authentication service |
| BCrypt (cost 12) and a password policy | Database leak, weak passwords | Account service |
| Role permission and plant scope checked on the server for every operation | Calling the API directly to bypass the interface | Business services (verified by the 192-cell matrix in 4.7) |
| Input validation and parameterised queries | Malformed data, SQL injection | API layer, data access |
| CORS restricted to configured origins | Cross-site use of a logged-in session | Security configuration |
| Append-only audit trail; secrets removed before logging | Repudiation; secrets leaking through logs | Audit outbox and database trigger |

HTTPS is provided by the hosting infrastructure, and headers such as a content security policy are not yet configured; neither is claimed as an application control. The audit trail is described as an append-only activity trail, not as tamper-proof.

## Frontend Interaction Design

The main interaction starts from a filtered document list. Staff open a side panel for a quick review or a full detail page for records with several related sections, such as a work order. Lists show skeleton rows while loading and offer a contextual action in the empty state when the user has permission. Forms keep the entered values when validation fails, so the user can correct the error without re-entering the document.

The selected plant scopes the operational screens. Navigation and actions follow the current user's permissions, and price and cost fields are shown only to roles allowed to see them. Operations that change stock or post or close documents ask for confirmation. After a successful write, the interface refreshes the affected document and related views. When a write conflicts with a newer version, the user can reload the current record and review the intended change before submitting again. The application supports English and Vietnamese; desktop and tablet layouts give priority to the document table, filters and actions, and wide tables scroll horizontally. The screen inventory is in Appendix A.1.

## Testing and Evaluation Strategy

Requirements are verified at complementary levels, using the test concepts of ISO/IEC/IEEE 29119-1 [35]:

- Backend unit tests (JUnit 5 and Mockito) check business rules in services, domain objects, mappers, validators and permission rules.
- Backend integration tests run on a real PostgreSQL 16 database in a container (Testcontainers) and check what mocks cannot: queries, all migrations from the first to the latest, optimistic locking and end-to-end HTTP flows.
- Frontend unit and interaction tests (Vitest), TypeScript checks and an English/Vietnamese message-key parity check.
- Requirement-based test cases are executed on the user interface with demonstration data; each case records the requirement, precondition, steps, expected and observed results, and the numbers of the documents it produced (Appendix A.3).
- An API permission matrix: a script signs in with each of the eight role accounts and calls the API directly, bypassing the interface, and compares every answer with the answer expected from the role's permissions.
- Re-tests of defects: a script replays the failed scenario with the same data on the version before the fix and on the corrected version, to show both that the defect was real and that the fix removes it.
- Performance is measured on the server and in the browser.

Test cases are designed so that each functional requirement has at least one main-flow case, the rules of Section 3.8 have exception cases, and quantities and amounts are tested at equivalence classes and boundaries (for example, delivering exactly, below and above the remaining quantity). An exception case checks the resulting document or stock as well as the error message.

The pass criteria are: every "Must" test case passes; all automated tests pass and CI is green on the main branch; and the NFR targets of Section 3.4.4 are met. Section 4.9 assesses each objective against these criteria; an objective with a missed target is reported as partially achieved, not as achieved. Performance is measured after warm-up runs, repeated 5 to 30 times and reported as the median; the server is additionally measured at 100, 500 and 1,000 generated items. These are single-user measurements, not load tests.

## System Operation and Deployment

Table: Startup and verification checklist
| Step | Command or action | Expected result |
|---|---|---|
| Start database and cache | `docker compose up -d postgres redis` | PostgreSQL 16 and Redis 7 containers are healthy |
| Start the backend | `mvn spring-boot:run` with the `dev` profile (or run the packaged jar) | Flyway applies migrations up to V101; the API listens under `/api` |
| Load demonstration data | Restore the VietWood backup, or run the demo seeding script | Company VIETWOOD, Binh Duong plant, eight role accounts |
| Start the frontend | `npm install` then `npm run dev` | The interface opens and the plant selector shows Binh Duong |
| Verify | Sign in with a role account; open sales orders, MRP runs and work orders | Lists load; actions follow the role's permissions |
| Hosted demonstration | Frontend: https://omniplant.vercel.app (Vercel); backend: https://manufacturingerp-yyov.onrender.com (Render, API under `/api`) | Same behaviour as the local environment; the acceptance test cases, role checks and screen-load measurements of Chapter 4 run on this deployment |

The deployment diagram below shows the hosted environment. The browser loads the Next.js frontend from Vercel, which forwards API calls through its `/api/backend` proxy to the Spring Boot backend running as a Docker container on Render; the backend uses PostgreSQL for business data, Redis for tokens, sessions and rate limits, and an SMTP server for activation and password codes.

![Deployment diagram of the hosted OmniPlant environment](docs/reports/diagrams/uml-deployment.png){width=16}

Every environment-specific value is read from an environment variable, so the same image runs locally and on Render. Only the variable names are listed; their values, in particular passwords and secrets, are kept outside the repository and outside this report.

Table: Backend environment variables by group
| Group | Variables | Purpose |
|---|---|---|
| Database | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `DB_POOL_MAX_SIZE` | PostgreSQL connection and pool size |
| Cache and sessions | `REDIS_HOST`, `REDIS_PORT`, `REDIS_USERNAME`, `REDIS_PASSWORD`, `REDIS_SSL_ENABLED` | Redis connection |
| Tokens | `JWT_SECRET`, `JWT_ISSUER`, `JWT_AUDIENCE`, `JWT_ACCESS_TOKEN_EXPIRY_MS`, `JWT_REFRESH_TOKEN_EXPIRY_MS`, `JWT_ABSOLUTE_SESSION_TIMEOUT_MS` | Signing key and lifetimes of access and refresh tokens |
| Web access | `SERVER_PORT`, `CORS_ALLOWED_ORIGINS`, `SECURITY_TRUSTED_PROXIES`, `RATE_LIMIT_ENABLED` | Port, allowed frontend origin, trusted proxy and rate limiting |
| Email | `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_PORT`, `MAIL_FROM`, `MAIL_SMTP_AUTH`, `MAIL_SMTP_STARTTLS` | SMTP account for activation and password codes |
| First administrator | `APP_BOOTSTRAP_ADMIN_ENABLED`, `APP_BOOTSTRAP_ADMIN_USERNAME`, `APP_BOOTSTRAP_ADMIN_EMAIL`, `APP_BOOTSTRAP_ADMIN_PASSWORD` | Creates the first administrator account on an empty database |
| Operations | `MANAGEMENT_SERVER_PORT`, `LOG_LEVEL_ROOT`, `LOG_LEVEL_APP`, `SPRINGDOC_SWAGGER_UI_ENABLED` | Health endpoint port, log levels, API documentation |

## Chapter Summary

Capstone Project 3 was developed in ten contract-first business phases, with CI on the backend and acceptance on the interface. The architecture remains a modular monolith, extended with purchasing and incoming quality, delivery, billing and production costing modules. Twenty functional and eight non-functional requirements, three detailed use cases, module ERDs of the main tables, eight state machine diagrams, three transaction sequences, a deployment diagram and three worked calculations make the design explicit, and the design decisions record why each choice was made and what it costs. Chapter 4 reports how the delivered system performed against these requirements.
