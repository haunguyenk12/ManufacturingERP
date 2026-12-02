# INTRODUCTION

## Project Background

Viet Nam's forestry exports reached a record of about USD 17.3 billion in 2024, of which timber and wood products accounted for about USD 16.3 billion; the United States was the largest market for timber and wood products, with more than 55% of the export value [1]. Binh Duong is one of the main production clusters, with wood exports above USD 4.2 billion in the first eight months of 2024 [2]; for this reason the demonstration dataset of this project places its factory in Binh Duong.

The main export markets increasingly expect manufacturers to know where their wood came from. Under the U.S. Lacey Act, an import declaration must state the scientific name of each plant, its value, its quantity and the country where it was harvested, and since 1 December 2024 the declaration phase covers additional products such as furniture [39]. In the European Union, Regulation (EU) 2023/1115 requires operators placing covered products, including wood products, on the market to exercise due diligence on their origin [14]; under the current schedule the main obligations apply to large operators from 30 December 2026 and to micro and small enterprises from 30 June 2027 [40].

The team draws an internal requirement from this context (our inference, not a legal analysis): to answer such questions, a furniture factory must be able to connect a delivered finished good with the material lots and suppliers used to make it, that is, to trace lots from goods receipt to delivery. This trace is only trustworthy if uninspected material cannot slip into production (Problem P2 below) and if production, delivery and invoicing are recorded on one chain of documents (Problem P3). OmniPlant keeps this internal chain; it does not file Lacey Act declarations or perform EUDR due-diligence assessments, which remain the responsibility of the businesses placing goods on the market.

A World Bank field study of Vietnamese SMEs adds a second constraint. Of the firms offered training and support to adopt an ERP platform, only about 35% were still using it roughly 18 months later, and limited time was the most commonly reported reason [3]. Small manufacturers therefore need a focused system built around a small set of role-specific documents rather than a general-purpose ERP suite.

OmniPlant targets discrete, make-to-order manufacturing in small and medium-sized enterprises: the factory makes countable products, such as a dining table or a dining chair, from multi-level bills of materials (a chair is built from a frame, a seat, paint and a carton, and the frame from wood parts); each product follows a routing of operations through work centers; and production starts from confirmed customer orders rather than from a forecast. This is the setting of the furniture workshops described above and of the demonstration dataset used in Chapter 4.

Capstone Project 1 analysed the problem and produced a prototype. Capstone Project 2 implemented the manufacturing loop from sales demand to quality-approved finished goods. Capstone Project 3 closes the loop on both sides: purchasing and incoming quality on the supply side, delivery, invoicing and collection on the demand side, together with capacity review and work-order costing.

## Problem Statement

The project addresses five operating problems of a small make-to-order furniture factory. Each problem is stated as an operating situation, its consequence and the supporting evidence.

Table: Operating problems addressed by Capstone Project 3
| ID | Operating situation | Operational consequence | Evidence |
|---|---|---|---|
| P1 | Material shortages are discovered late, and the planner cannot see which shortages are already covered by purchase orders on the way. | The line stops for material, or the buyer orders the same material twice. | Material shortages are a real and volatile constraint for Vietnamese manufacturers: in the national quarterly survey of 6,239 manufacturing enterprises, 27.3% reported that shortages of raw materials, fuel and materials affected their production in the first quarter of 2026, 7.6 percentage points more than in the previous quarter [41]. Standard MRP practice nets scheduled receipts when computing net requirements [7][8]. |
| P2 | Purchased material that has not been inspected can still be taken into production. | Defective material ends up in finished goods, which must be reworked or scrapped. | ISO 9001:2015 requires control of externally provided products before use and control of nonconforming outputs [10]. |
| P3 | "Production finished" is read as "delivered" and "paid". | Sales staff cannot say how much is still to be delivered or collected, and cash arrives late. | Collection is a distinct risk for Vietnamese firms: in the first payment-practices survey Atradius published for Viet Nam, 48% of the value of B2B sales on credit was not paid by the due date, about 6% was written off as uncollectable, and 70% of the surveyed companies attributed their customers' late payment to liquidity problems [43]. Knowing what remains to be collected requires delivery, billing and collection to be recorded as separate figures (our inference). |
| P4 | A work order is closed without comparing planned and actual cost. | Quotations and pricing decisions lack a cost basis. | Standard costing and variance analysis are established tools for controlling production cost [12]. Simulated illustration from the demonstration data: a work order for 10 chairs cost VND 889,861.11 more than its standard, all of it in labour and overhead (Section 3.7.3). |
| P5 | Delivery dates are promised without seeing the load on work centers. | Deliveries are late and overtime is unplanned. | Capacity checking is a step of production planning [8]. Simulated illustration from the demonstration data: the painting line was loaded with 12,150 minutes of work against 8,160 minutes of working time in the planning period (TC-08). |

These problems are harder for SMEs because resources are scarce and digital tools are hard to sustain: only about 35% of firms kept using an ERP platform after about 18 months [3]; managers hold several roles and resources are limited [4]; SMEs differ from large enterprises in the resources available for ERP [5]; and leading Vietnamese wood and furniture manufacturers have been cited as examples of international ERP projects that did not succeed despite large spending [6].

## Project Objectives

Each objective has a measurable acceptance criterion and a place in this report where it is verified. Test case identifiers refer to the catalogue in Appendix A.3.

Table: Project objectives and acceptance criteria
| ID | Objective | Addresses | Acceptance criterion | Verified in |
|---|---|---|---|---|
| O1 | Close the replenishment loop | P1 | BUY proposals convert into purchase orders, in parts, without duplicates on resubmission; a later MRP run counts the open purchase quantity as scheduled supply and does not propose it again. | TC-04, TC-05; 4.4 |
| O2 | Enforce quality gates on purchased and finished goods | P2 | Held, rejected or expired quantities are never available to MRP, reservation, material issue or delivery; inspection decides accepted and rejected quantities and splits child lots with a reason. | TC-07, TC-13, TC-25; 4.5 |
| O3 | Show work-center load before release | P5 | Overload is shown per work center and period in the preview; a manual schedule adjustment is saved and the load is recalculated. | TC-08, TC-09 |
| O4 | Preserve end-to-end traceability | P2, P3 | From a delivery, staff can trace back to the finished-goods lot, production receipt, work order, material issue, raw-material lot, incoming inspection and goods receipt. | TC-23; 4.4 |
| O5 | Reconcile partial order-to-cash | P3 | Deliveries never exceed the remaining quantity; invoices never exceed the delivered quantity and partial invoices add up to the single-invoice amount; payments never exceed the outstanding balance; one payment can settle several invoices. | TC-14 – TC-18; 4.4 |
| O6 | Explain and close work-order cost | P4 | Planned, actual and variance amounts are shown for material, labour and overhead; a hand calculation matches the system to the dong; the close checklist blocks closing while quality or cost sources are unresolved. | TC-19, TC-20, TC-28; 3.7.3 |
| O7 | Protect access and data integrity | P1–P5 | every API call outside a role's permissions in the tested role–operation matrix is refused; resubmitting the same command creates no duplicate document; a logged-out session cannot be reused. | TC-04, TC-24, TC-27; 4.7 |
| O8 | Ensure software quality | — | All automated tests pass and CI is green on the main branch; the performance targets of NFR-04 are met. | 4.6, 4.7 |

## Project Scope

### In Scope for Capstone Project 3

The scope follows the ten parts of the business flow that the team fixed at the start of Capstone Project 3: sales orders and reservation; MRP; purchasing support (purchase orders and partial receipts); incoming quality control; routing, work centers, shifts, calendars and capacity; work-order execution and WIP; production receipt and finished-goods quality control; delivery; invoicing and customer payment; and production costing, variance and work-order close. Supporting platform functions are Excel import of master data, account administration with first-time activation by emailed code, role and plant-scoped access control, and an audit trail.

### Out of Scope and Deferred

Machine and shop-floor integration (MES, PLC, IoT), real-time OEE and automatic schedule optimisation are out of scope. Invoices are internal commercial records: issuing statutory electronic invoices under Decree No. 254/2026/ND-CP [13], bank settlement and a general ledger are outside the system, as are supplier payables, requests for quotation and multi-level purchase requisition approval. Production cost in scope is management costing based on standard prices captured at release; a general inventory and WIP valuation ledger (weighted average or FIFO) is deferred, and Section 4.10.3 explains what the cost figures can and cannot be used for. Customer returns of delivered goods and credit notes (returning unused material from a work order to stock is in scope and is a different function), customer credit limits, multiple currencies, serial tracking in the user interface and fractional-ratio BOMs (beyond six decimal places per unit) are also deferred.

### Continuity from Capstone Project 2

The Capstone Project 2 report recommended five extensions and recorded a number of known limitations. Both are summarised and traced below, so that this report can be read on its own. An item is marked as delivered only when both the backend and the user interface are complete and were accepted on the user interface.

Table: Capstone Project 2 recommended extensions and their Capstone Project 3 status
| # | Capstone Project 2 recommendation | Capstone Project 3 status | Remaining |
|---|---|---|---|
| 1 | Purchasing and scheduled receipts | Delivered: purchase orders, partial receipts, incoming inspection; open purchase quantities are scheduled supply in MRP | Supplier payables |
| 2 | Delivery and invoicing | Delivered: partial delivery, invoicing from delivered quantities, partial customer payment | Credit limits, statutory e-invoicing |
| 3 | Costing and variance | Delivered at management level: standard prices frozen at release; on finalisation the cost is attached to the order's finished goods as a value-only entry (a money value without a quantity) | A full inventory and WIP valuation ledger |
| 4 | Dedicated quality management | Partly delivered: quantity-based inspection in several passes for purchased and finished goods, child-lot splitting, a separate QC Inspector role | Inspection plans, measurements, corrective actions |
| 5 | MES/OEE and finite scheduling | Partly delivered for scheduling: work-center load, preview and manual adjustment | MES, OEE, schedule optimisation |

Table: Capstone Project 2 limitations and their Capstone Project 3 resolution
| Capstone Project 2 limitation | Capstone Project 3 resolution |
|---|---|
| BUY recommendations did not become scheduled supply. | Resolved: BUY converts into a purchase order; confirmed open quantities count as scheduled supply in the next MRP run (TC-05). |
| Capacity planning was advisory only. | Kept advisory on purpose: overload warnings, preview and manual adjustment, no automatic optimisation. |
| The Manager role both approved production receipts and performed QC. | Separated: approval and inspection use distinct permissions; QC decisions belong to the QC Inspector role. |
| Detailed manufacturing cost was unavailable. | Resolved at management level: release-time standards and recorded consumption and time give cost and variance per work order. |
| Execution was manual, with no MES, PLC or IoT integration. | Unchanged: operator entry remains the source of execution data. |
| Edge cases around duplicate submission and availability. | Verified: resubmitting the same command creates one purchase order (TC-04); expired, held and rejected stock is excluded from planning, reservation, issue and delivery (TC-25 and the backend re-test described in Section 4.5). |

## Capstone Project 3 Contributions

### Core Contributions

Capstone Project 3 makes four design contributions. Each addresses a factory problem from Section 1.2 and is supported by test evidence in Chapter 4.

Table: Core design contributions
| ID | Contribution | Design idea | Problem | Evidence |
|---|---|---|---|---|
| C1 | Quality-gated availability | One availability rule shared from receipt to delivery: only AVAILABLE, unexpired quantity counts for MRP, reservation, material issue and delivery. Inspection is by quantity, in several passes, and splits child lots; it applies to purchased and finished goods alike. Capstone Project 2 had a hold gate only for finished goods. | P1, P2 | TC-07, TC-13, TC-25; backend re-test of expired lots (4.5); 4.3.1, 4.3.3 |
| C2 | Separated order-to-cash progress | Production, delivery, billing and collection are four separate figures of one sales order, bound together: invoice ≤ delivered, payment ≤ outstanding; amounts are computed by the system so that partial invoices always add up to the single-invoice amount. Capstone Project 2 stopped at "received into stock". | P3 | 4.4; TC-14 – TC-18 |
| C3 | Explainable work-order cost | Standard prices and hourly rates are frozen at release; actual cost is recorded consumption and time valued at those prices; variance is split into material, labour and overhead; a checklist reconciles the order before close. Capstone Project 2 did not compute cost. | P4 | TC-19, TC-20, TC-28; WO-0001 example (3.7.3) |
| C4 | Closed-loop replenishment | BUY proposals become draft purchase orders, in parts and without duplicates; confirmed open purchase quantities are counted as scheduled supply by the next MRP run, so the same need is not proposed twice; receipts enter the quality gate of C1. Capstone Project 2 stopped at the BUY proposal. | P1 | TC-04, TC-05; 4.3.1 |

Foundational properties such as duplicate-submission protection, version checks and the append-only stock ledger are conditions for C1–C4 to hold; they are described as design decisions in Section 3.9 rather than counted as separate contributions.

### Delivered Functional Scope

The delivered scope extends from confirmed sales demand to replenishment, production, quality release, delivery and collection: the BUY → purchase order → receipt on hold → inspection loop; commercial MRP, that is, an MRP run started from selected confirmed sales-order lines, which plans only the part of each line not already covered by reserved stock and whose proposals can be converted into work and purchase orders (with open purchase orders counted as supply and the safety-stock target added once per stock pool, meaning once for the stock of one item in one warehouse, however many demand lines draw on it); capacity-aware scheduling; execution by operation with WIP and material return; partial delivery, invoicing and payment; and management costing with work-order close. Section 4.1 relates these workflows to the functional requirements. The eight business roles are a configuration of the dynamic RBAC model rather than a contribution in themselves.

## Report Structure

Chapter 1 has set out the industrial context, problems, objectives, scope and contributions. Chapter 2 relates the workflow to manufacturing practice and to reference patterns from existing ERP systems. Chapter 3 presents the development process, architecture, requirements, business processes, data and behavioural design, design decisions and test strategy. Chapter 4 reports the implementation and the test, measurement and traceability results, and discusses their business meaning and limitations. Chapter 5 concludes and states the conditions for a pilot deployment.
