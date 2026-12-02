# RESULTS AND DISCUSSION

## Implementation Results

In this chapter, "implemented" means that an operational screen and its backing workflow are present and were exercised; the verification column states the observed scope of each result. Test case numbers (TC-01 to TC-30) refer to the catalogue in Appendix A.3, which gives the precondition, action, expected outcome and observed outcome of each case.

Table: Implementation results by business module
| Module | Delivered behaviour | FR | Observed verification |
|---|---|---|---|
| Sales order and reservation | Confirm a priced order; reserve or release available finished goods | FR-01 – FR-02 | Confirmed orders and the reservation workflow were exercised (TC-01, TC-02) |
| Material planning | Plan confirmed demand, explode BOMs, convert MAKE and BUY proposals | FR-03 – FR-04 | VietWood runs for 20 and 21 tables completed; the 21-table run expanded a one-unit tabletop shortage to panel and paint (TC-03); proposal conversion was exercised (TC-04) |
| Purchasing | Create and confirm a purchase order, receive in parts, close an open remainder | FR-04 – FR-05 | A purchase order was confirmed and received as 12 kg and 8 kg (TC-06) |
| Incoming QC | Post receipts to HOLD; release accepted quantities by inspection | FR-06 | Several inspection decisions were recorded and usable stock was checked (TC-07) |
| Production design and capacity | Routings, work centers, shifts and calendars; load review and manual adjustment | FR-07 | VietWood showed an overload and the adjusted packing window after a fresh board load (TC-08, TC-09) |
| Work-order execution and WIP | Reserve, release, issue, report operations, return unused material | FR-08 – FR-10 | Release, execution, rework and material return were exercised (TC-10, TC-11) |
| Production receipt and QC | Approve receipts; release by quality disposition with lot ancestry | FR-11, FR-20 | Partial decisions and parent–child lots were verified (TC-12, TC-13) |
| Delivery | Partial deliveries from eligible stock | FR-12, FR-20 | Two deliveries of 4 and 6 units; the over-delivery guard was checked (TC-14, TC-15) |
| Billing and collection | Invoice deliveries; allocate customer payments | FR-13 – FR-14 | Two invoices settled by one payment; over-allocation refused (TC-16 – TC-18) |
| Management costing and close | Captured standards, cost and variance, closing a reconciled order | FR-15 | Isolated orders closed on VietWood; closing was blocked while QC or material reconciliation was open (TC-19, TC-20, TC-28) |
| Cross-cutting functions | Excel import, scoped access, account activation by email, audit | FR-16 – FR-19 | Supplier import, live email activation, the 8-role permission matrix and audit read-back passed (TC-21, TC-22, TC-24, TC-26) |

## Demonstration Dataset and Test Environment

The results use simulated data for a fictitious company, VietWood Furniture Co., Ltd., with one plant in Binh Duong, five warehouses (raw material, WIP, finished goods, QC and scrap), eight role accounts, twelve items (two finished goods — a dining table and a dining chair —, two semi-finished goods and eight raw materials), four BOMs, four routings, four work centers, two suppliers, two customers and prices in VND. The initial state is: PO-0001 fully received and inspected (GRN-0001); PO-0002 confirmed and not yet received; SO-0001 (5 tables and 20 chairs) confirmed; SO-0002 in draft; WO-0001 (10 chairs) closed with finished lot CHAIR-L001; WO-0002 (5 tables) in progress with 2 of 5 good; paint below its reorder point and cartons below their safety stock. The active table and chair BOMs are shown in Figure FE-31 and Figure FE-32.

![FE-31 — BOM tree of the dining table (FG-DINING-TABLE) in the VietWood dataset](report/cp3/assets/fe-2026-12-02/fe-31.jpg){width=15}

![FE-32 — BOM tree of the dining chair (FG-DINING-CHAIR) in the VietWood dataset](report/cp3/assets/fe-2026-12-02/fe-32.jpg){width=15}

The team ran the 30 acceptance cases, retests and role checks on the hosted VietWood deployment. Sections 4.3 and 4.4 use the saved records viewed in the English interface. The chair order SO-000002 illustrates planning through payment, while a separate tracked work order illustrates finalised costing and close. Server-side measurements used a copy of the VietWood data in a separate database. For the cross-plant test (TC-24), the team added a Dong Nai plant, one finished-goods warehouse, a plant-scoped Sales Officer account and a draft order.

Documents are identified in this chapter by the numbers the system assigns to them; the prefix shows the document type.

Table: Document number prefixes used in this chapter
| Prefix | Document | Prefix | Document |
|---|---|---|---|
| SO | Sales order | MI | Material issue |
| RUN | MRP run | PE | Production report (output and time reported for an operation) |
| PO, PO-MRP | Purchase order (PO-MRP: created from an MRP BUY proposal) | MR | Material return |
| GR, GRN | Goods receipt | PR | Production receipt |
| WO | Work order | CST | Cost calculation of a work order |
| MRP-… | Work order created from an MRP MAKE proposal | DN | Delivery note |
| -A1, -R1 | Lot suffix: child lot accepted (A) or rejected (R) by inspection | INV, PAY | Sales invoice, customer payment |

Two numbering styles appear. Documents loaded with the initial dataset carry four-digit numbers chosen by the loading script (SO-0001, PO-0001, WO-0001); documents created through the interface during testing receive the system's own six-digit numbers (SO-000001, GR-000001). Records prepared specially for one test case carry the tag CP3-QA in their code, for example work order WO-CP3-QA-WIP-1130 or lot CP3-QA-1129-TRACE-FG-A1, and those of the cross-plant test carry the tag XPLANT (SO-XPLANT-DN). Appendix A.3 calls such prepared starting data a fixture.

Table: Test environments
| Environment | Use | Details |
|---|---|---|
| VietWood deployment | Business results in Sections 4.3–4.4, 30 acceptance cases, retests, eight-role checks and screen timing | Hosted system, frontend at https://omniplant.vercel.app (Vercel), backend at https://manufacturingerp-yyov.onrender.com (Render), with the VietWood data; English interface |
| Backend test environment | Automated tests, API permission matrix, server timing, re-test of the MRP defect | Windows 11 laptop (Intel Core i7-13620H, 15.8 GB RAM), JDK 21, PostgreSQL 16.11, database schema version 101; a copy of the VietWood data in a separate database |

## Results by Business Module

Sections 4.3.1–4.3.4 follow VietWood sales order SO-000002 from planning to payment. Section 4.3.5 uses the separate closed order WO-CP3-QA-1129-TRACE to illustrate finalised production costing. Section 4.3.6 shows supporting screens. The calculation example in Section 3.7.3 uses WO-0001.

### Plan-to-Procure and Incoming QC

**Decision:** what to make and buy, and whether receipts are available for use. SO-000002 requested 20 chairs at VND 900,000 each. The first MRP run proposed making 10 chairs and buying 45 cartons. A four-carton purchase order (PO-MRP-ECCEE7DF) counted as open supply when RUN-260BF8B4 recalculated the carton requirement to 41. GR-000001 and GR-000002 posted three and one cartons respectively. Inspection of the first receipt accepted one, rejected one and left one pending. The second receipt still had one pending. The screens demonstrate contributions C4 (conversion of a BUY proposal) and C1 (receipt on hold and inspection by quantity).

![FE-33 — Sales order SO-000002 shows 20 chairs ordered at VND 900,000 each](report/cp3/assets/fe-2026-12-02/fe-33.jpg){width=15}

![FE-34 — MRP run RUN-260BF8B4 shows net requirements of 10 chairs and 41 cartons](report/cp3/assets/fe-2026-12-02/fe-34.jpg){width=15}

![FE-35 — Posted goods receipt GR-000001 records three cartons in WH-RM](report/cp3/assets/fe-2026-12-02/fe-35.jpg){width=15}

![FE-36 — GR-000001 QC shows one carton accepted, one rejected and one pending](report/cp3/assets/fe-2026-12-02/fe-36.jpg){width=15}

On VietWood, the multi-level case was verified separately: a 21-table order expanded a one-unit tabletop shortage to the level-two components, one wood panel and 0.3 litres of paint (Figure FE-37). For paint the run computed net = gross + target − coverage = 0.3 + 20.0 − 16.1 = 4.2 litres, where 20.0 litres is the paint target (the larger of its safety stock and reorder point) and 16.1 litres the available stock.

![FE-37 — TC-03. The level-two paint requirement in RUN-235E6B30 shows 0.3 L gross, 16.1 L available and 4.2 L net](report/cp3/assets/fe-2026-12-02/fe-37.jpg){width=15}

### Production Execution and WIP

**Decision:** whether material is available for release, and how far production has progressed. The planner reserved the required material and released work order MRP-F62B4C80C077 for ten chairs. Posted issue MI-A770582E issued ten frames, ten seats, one litre of paint and ten cartons. After rework, the order finished with nine good chairs and one scrapped unit. Material return MR-2A73F583 recorded the unused frame, seat, paint and carton.

![FE-38 — Completed work order MRP-F62B4C80C077 links the MRP run and both deliveries](report/cp3/assets/fe-2026-12-02/fe-38.jpg){width=15}

![FE-39 — Posted issue MI-A770582E shows four material lines for MRP-F62B4C80C077](report/cp3/assets/fe-2026-12-02/fe-39.jpg){width=15}

### Production Receipt and Finished-Goods QC

**Decision:** which finished goods may be sold. PR-D738E7EF recorded nine chairs under parent lot CP3-QA-1129-CHAIR. The first inspection accepted seven into lot -A1 and rejected one into lot -R1. One unit remained on hold in the parent lot (TC-13). The follow-up accepted that unit into lot -A2, leaving eight accepted, one rejected and none pending.

![FE-40 — Approved production receipt PR-D738E7EF records nine dining chairs in WH-FG under lot CP3-QA-1129-CHAIR](report/cp3/assets/fe-2026-12-02/fe-40.jpg){width=15}

![FE-41 — TC-13. The first QC decision records seven accepted in lot -A1 and one rejected in lot -R1. The follow-up accepts the last unit in lot -A2](report/cp3/assets/fe-2026-12-02/fe-41.jpg){width=15}

### Delivery, Invoicing and Payment

**Decision:** what to deliver, how much to invoice and how much remains to collect. DN-000001 and DN-000002 delivered four and three chairs. INV-000001 and INV-000002 billed VND 3,600,000 and VND 2,700,000. The simulated payment PAY-000001 allocated VND 6,300,000 to settle both invoices. SO-000002 shows eight units accepted by QC and seven delivered, with VND 6,300,000 invoiced and collected. The separate indicators demonstrate contribution C2.

![FE-42 — Paid invoice INV-000001 shows VND 3,600,000 collected and zero outstanding](report/cp3/assets/fe-2026-12-02/fe-42.jpg){width=15}

![FE-43 — VietWood order SO-000002 shows eight chairs accepted by QC and seven delivered, with VND 6,300,000 invoiced and collected](report/cp3/assets/fe-2026-12-02/fe-43.jpg){width=15}

### Production Costing and Work Order Close

**Decision:** how far actual cost deviates from the baseline, and whether an order can close. The separate tracked order WO-CP3-QA-1129-TRACE was finalised in CST-DDB277D8 at VND 7,666.67, comprising VND 1,000 material, VND 5,000 labour and VND 1,666.67 overhead. The interface shows a VND 3,222.22 planned cost and VND 4,444.44 variance. The variance is computed from the unrounded amounts (7,666.666667 − 3,222.222222 = 4,444.444445) and only then displayed with two decimals, so it reads 4,444.44 rather than the 4,444.45 obtained by subtracting the two displayed figures (Section 3.7.3). The chair order was production-completed and its cost source had changed after the follow-up QC, so its preview remained unfinalised (TC-28). Section 4.5 shows the separate WIP reconciliation gate on WO-CP3-QA-WIP-1130. Together the cases illustrate contribution C3.

![FE-44 — Closed work order WO-CP3-QA-1129-TRACE shows actual cost of VND 7,666.67](report/cp3/assets/fe-2026-12-02/fe-44.jpg){width=15}

### Supporting Modules

Table: Supporting modules
| Module | Role in the flow above | Main screen | Supplementary screens (Appendix A.6) |
|---|---|---|---|
| Master data and engineering | Multi-level BOMs and routings used by MRP and work orders | BOM tree of FG-DINING-TABLE (Figure FE-31, Section 4.2) | Item master, routing detail, data import |
| Sales order and reservation | Source of demand; reserves available finished goods | Sales order detail (Figure FE-45) | Sales order list |
| Capacity and scheduling | Overload warning before release | Capacity preview (Figure FE-46) | Work centers, shifts and calendars |
| Administration, access control and audit | Who may do what in which plant | User assignment (Figure FE-47) | Roles, permissions, audit log |

![FE-45 — VietWood stock-eligibility order SO-000007 shows eight ordered units and separate stock, QC and delivery indicators](report/cp3/assets/fe-2026-12-02/fe-45.jpg){width=15}

![FE-46 — Capacity preview for 100 dining tables shows the Assembly Team overloaded by 575 resource minutes](report/cp3/assets/fe-2026-12-02/fe-46.jpg){width=15}

![FE-47 — User assignments show the demo roles and their Binh Duong, Dong Nai or global access scopes](report/cp3/assets/fe-2026-12-02/fe-47.jpg){width=15}

## End-to-End Traceability Reconciliation

The table below reconciles the VietWood chair order through payment. The final row shows costing and close on a separate tracked work order. The figure column identifies the screen that supports each step. Quantities and payments are simulated.

Table: VietWood reconciliation of the chair order and separate costing case
| Stage | Document | Expected | Observed | Match | Shown in |
|---|---|---|---|---|---|
| Sales demand | SO-000002 | 20 chairs at VND 900,000 each | 20 ordered, eight accepted by QC | Yes | Figure FE-33 |
| Planning | RUN-260BF8B4 | MAKE 10 chairs and account for four open cartons | MAKE 10, carton net 41 after open supply | Yes | Figure FE-34 |
| Purchasing and incoming QC | PO-MRP-ECCEE7DF, GR-000001, GR-000002 | Receive four cartons and record QC by quantity | 3 + 1 received. First receipt: 1 accepted, 1 rejected, 1 pending. Second: 1 pending. | Yes | Figure FE-35, Figure FE-36 |
| Production preparation | MRP-F62B4C80C077 | Reserve required material before release | Reservation and release succeeded for ten chairs | Yes | Figure FE-38 |
| Issue and execution | MI-A770582E, MR-2A73F583 | Issue materials and reconcile output and unused quantities | Four material lines issued. Nine good and one scrap after rework. Unused quantities returned. | Yes | Figure FE-39 |
| Finished-goods receipt and QC | PR-D738E7EF | Approve nine and track inspection decisions | Approved 9. Final QC: 8 accepted, 1 rejected, 0 pending. | Yes | Figure FE-40, Figure FE-41 |
| Delivery | DN-000001, DN-000002 | Ship 4 + 3 from accepted stock | Seven chairs delivered | Yes | Figure FE-38, Figure FE-43 |
| Billing | INV-000001, INV-000002 | Bill delivered quantities at VND 900,000 each | VND 3,600,000 + 2,700,000 = 6,300,000 | Yes | Figure FE-42, Figure FE-43 |
| Collection | PAY-000001 | Allocate VND 6,300,000 to both invoices | Both paid, zero outstanding | Yes | Figure FE-42, Figure FE-43 |
| Cost and close (TC-19) | WO-CP3-QA-1129-TRACE, CST-DDB277D8 | Finalise cost on the separate tracked order | VND 7,666.67 finalised. Work order Closed. | Yes | Figure FE-44 |

The chair run used cartons without lot tracking, so individual cartons cannot be traced to either receipt. The separate tracked costing case also verified traceability backwards from a delivery: delivery DN-000003 issued one unit from accepted lot CP3-QA-1129-TRACE-FG-A1; production receipt PR-3C7D1278 and its quality decision linked that lot to work order WO-CP3-QA-1129-TRACE; material issue MI-9AC62E48 identified source lot CP3-QA-1129-RAW-A-A1, which was created by the incoming inspection of goods receipt GR-000003. The source lot decreased from 8 to 7 kg after the issue (TC-23).

## Requirement-Based Test Results

All 30 test cases of the catalogue in Appendix A.3 passed. The first acceptance round recorded 29 passes and one failure; the failure was corrected and the case re-tested. This result is kept apart from two findings outside the catalogue: the role check in Section 4.7 found that the plant-scoped Sales Officer account could not yet create an order on the hosted system (TC-01 verified creating, pricing and confirming an order, but not with that account), and one screen-load target was missed (Section 4.7). Both are listed as limitations in Section 4.11 and reflected in Section 4.9.

Table: Test results by area
| Area | Test cases | Passed |
|---|---|---|
| Sales and reservation | TC-01, TC-02, TC-30 | 3/3 |
| Planning and purchasing | TC-03 – TC-07 | 5/5 |
| Capacity | TC-08, TC-09 | 2/2 |
| Execution, receipt and QC | TC-10 – TC-13 | 4/4 |
| Delivery, billing and collection | TC-14 – TC-18 | 5/5 |
| Costing and close | TC-19, TC-20, TC-28 | 3/3 |
| Platform, security and traceability | TC-21 – TC-27 | 7/7 |
| Performance measurement | TC-29 | 1/1 |
| Total |  | 30/30 |

**Defect cycle of TC-03.** During acceptance, a commercial MRP run for 20 tables returned HTTP 422 on the hosted system. The backend developer replayed the same scenario with a script on a clean copy of the VietWood data, first with the version before the fix: the run failed with the same error, and the server log showed a foreign-key violation — the database refused a row that pointed to another row not yet written — when the pending-QC supply of a level-two component was saved before the requirement line it referred to. The fix saves all requirement lines first. With the corrected version, the same script passed all 17 of its checks: the run completed, all three BOM levels were exploded, and the five panels waiting for QC were reported to the planner but not counted as available. After the fix was deployed to the Render backend, TC-03 was re-run on the hosted VietWood system and passed (RUN-B89DC3A8 and RUN-235E6B30). The same script also showed that an expired lot was excluded from MRP and from delivery sources (available chairs dropped from 10 to 0), which TC-25 confirmed on the interface.

![FE-48 — TC-25. RUN-42569B40 separates 7 kg available and 10 kg pending QC](report/cp3/assets/fe-2026-12-02/fe-48.jpg){width=15}

![FE-49 — TC-25: the Expired filter in the raw-material warehouse returns the expired lot prepared for this test](report/cp3/assets/fe-2026-12-02/fe-49.jpg){width=15}

![FE-50 — TC-25: the lot detail shows the Expired badge and the expiry date of the same lot](report/cp3/assets/fe-2026-12-02/fe-50.jpg){width=15}

**Exception cases.** All eleven exception cases planned for this section were exercised:

- held and rejected lots are absent from reservation and delivery sources;
- expired lots are excluded from MRP and delivery sources (TC-25 and the backend re-test above);
- an issue above the BOM waits for approval (TC-10), and its requester sees only Cancel while the Plant Director approves or rejects (MI-99CB3049);
- a Production Worker cannot reach the approval screen, and the API refuses it with 403;
- resubmitting the same command creates one purchase order (TC-04);
- saving an outdated sales order version is refused while the entered values are kept for comparison (SO-000009);
- an account limited to another plant can read its own order and is refused the Binh Duong order (Figure FE-51 and Figure FE-52);
- an invoice above the delivered quantity and a payment above the outstanding balance are refused (TC-16, TC-18);
- closing is blocked while unused material remains in WIP (work order WO-CP3-QA-WIP-1130, described below);
- a re-run of MRP counts the open purchase order as supply (TC-05).

![FE-51 — TC-24: the Sales Officer of the Dong Nai plant opens the plant's draft order SO-XPLANT-DN](report/cp3/assets/fe-2026-12-02/fe-51.jpg){width=14}

![FE-52 — TC-24: the same session sees "Insufficient permissions" for the Binh Duong order SO-000005](report/cp3/assets/fe-2026-12-02/fe-52.jpg){width=14}

For the closing case, work order WO-CP3-QA-WIP-1130 was completed with one unit accepted by QC and a passing valuation check. With 1 kg issued and 0.5 kg consumed, the checklist showed material reconciliation as the only blocker after preview CST-2CAA7744. Return MR-991371DA moved the remaining 0.5 kg back to its source and invalidated the preview; the new preview CST-8E283FC4 showed VND 1,833.33 with every check passing, and the order was finalised and closed.

![FE-53 — Saved preview CST-2CAA7744 for WO-CP3-QA-WIP-1130, calculated before the material return and viewed later in cost run history](report/cp3/assets/fe-2026-12-02/fe-53.jpg){width=15}

![FE-54 — Material return MR-991371DA puts 0.5 kg back into the source lot in the raw-material warehouse](report/cp3/assets/fe-2026-12-02/fe-54.jpg){width=15}

![FE-55 — The work order's material line, read back after close: 1 kg issued, 0.5 kg consumed, 0.5 kg returned, nothing unused or returnable](report/cp3/assets/fe-2026-12-02/fe-55.jpg){width=15}

![FE-56 — Finalised cost run CST-8E283FC4 after the return shows VND 1,833.33 actual cost, including VND 500 of material](report/cp3/assets/fe-2026-12-02/fe-56.jpg){width=15}

![FE-57 — TC-20: WO-CP3-QA-WIP-1130 is Closed, with one unit accepted by QC, none pending and an actual cost of VND 1,833.33](report/cp3/assets/fe-2026-12-02/fe-57.jpg){width=15}

## Automated Test Results

Table: Automated test results
| Suite | Scope | Result |
|---|---|---|
| Backend unit | Business rules, validators, permission rules (repositories mocked) | All passed |
| Backend integration | Real PostgreSQL 16 in a container: queries, all migrations, optimistic locking, end-to-end HTTP flows | All passed |
| Frontend unit and interaction (Vitest) | Components, API adapters and user interactions | All passed |
| Frontend coverage run (Vitest V8) | Selected implementation files | All passed |
| Backend CI (GitHub Actions) | Build, unit and integration tests on every push | Green on the main branch; the last eight runs passed |

The full backend build took 4 minutes 51 seconds. Backend line and branch coverage (JaCoCo) is 84.9% and 70.7% including integration tests, and 75.8% and 63.9% for unit tests alone. Coverage is lowest in invoicing and payments and in delivery (14% and 22% of lines from unit tests alone, 63% and 55% with integration tests), because these modules are mainly verified through HTTP-level integration tests. Frontend coverage was measured only for four selected files (session, stock API and commercial API): 81.68% of lines and 70.55% of branches; the full-application coverage run was stopped because instrumentation made tests time out, so this figure is not a coverage of the whole frontend. The frontend TypeScript and English/Vietnamese key checks passed and a Webpack production build generated all 48 pages; the default Turbopack build did not complete on Windows.

## Non-functional Measurements

**Server response time.** A script sent each request to the API on the backend test environment, with one user and client and server on the same machine; the table gives the median after warm-up runs:

Table: Server response time on the demonstration dataset
| Operation | Data size | Runs | Median | Target |
|---|---|---|---|---|
| Run MRP | Demo dataset (12 items, 2 demand lines) | 10 | 102 ms | ≤ 1 s |
| Open MRP run detail | 6 requirement lines | 30 | 32 ms | ≤ 300 ms |
| List work orders | 20 per page | 30 | 43 ms | ≤ 300 ms |
| Open sales order detail | 2 lines | 30 | 39 ms | ≤ 300 ms |
| Post a delivery | 1 line, 1 lot | 8 | 53 ms | ≤ 500 ms |

**MRP on larger data.** Items, BOMs, settings and sales orders were generated through the REST API at three sizes, with three-level BOMs and no stock, so every demand line had to be exploded completely:

Table: MRP run time at increasing data size
| Items (FG / SFG / RM) | BOM lines | Requirement lines per run | Runs | Median | Range |
|---|---|---|---|---|---|
| 100 (5 / 15 / 80) | 95 | 100 | 5 | 0.5 s | 482 – 556 ms |
| 500 (25 / 75 / 400) | 475 | 500 | 5 | 2.3 s | 2.2 – 2.4 s |
| 1,000 (50 / 150 / 800) | 950 | 1,000 | 5 | 6.0 s | 5.9 – 6.4 s |

Run time grows almost linearly with the number of requirement lines (about 6 ms per line): ten times more data took about twelve times longer. At 1,000 items a planner waits about six seconds for a synchronous run, which meets the ≤ 10 s target and remains usable interactively; much larger data should move MRP to background runs.

**Screen load time.** The team fixed these targets before measuring. Each operation was measured ten times on the VietWood deployment with normal browser caching; the browser was driven by an automation tool, and its small overhead is included in the times:

Table: Screen load time on the VietWood deployment
| Screen and operation | Runs | Median | Target | Result |
|---|---|---|---|---|
| Reopen sales order detail | 10 | 1,135.5 ms | 1,000 ms | Fail |
| Reload work order list | 10 | 1,692.5 ms | 2,500 ms | Pass |
| Reload MRP run detail | 10 | 1,934 ms | 3,000 ms | Pass |

The sales order detail missed its target by 135.5 ms, while the server answers the same request in 39 ms; the gap therefore lies in the browser and network path rather than in the API. The result is reported as measured. An earlier measurement used a different window size (413.5, 1,625 and 1,982.5 ms); because its conditions differ, it is not used for the verdict.

**Permission matrix at the API level.** A script signed in with each of the eight role accounts and called 24 operations (11 reads, 13 writes) directly on the API, bypassing the interface. The expected answer of every call was written down beforehand from the role's permissions and the operation's server-side rule. All 192 calls (8 roles × 24 operations) gave the expected answer: 145 unauthorised calls were refused with HTTP 403 and 47 authorised calls passed the permission layer. The number of rows in the database tables was the same before and after the run, so no refused call changed data. The table below shows 12 of the 24 operations; its columns use short codes for the business roles defined in Chapter 3: PD Plant Director, PP Production Planner, SK Storekeeper, PU Purchasing Officer, SL Sales Officer, PS Production Supervisor, PW Production Worker and QI QC Inspector.

Table: API permission matrix (subset; "Yes" = passed the permission layer, "403" = refused)
| Operation | PD | PP | SK | PU | SL | PS | PW | QI |
|---|---|---|---|---|---|---|---|---|
| List work orders | Yes | Yes | Yes | 403 | 403 | Yes | Yes | Yes |
| List sales orders | Yes | Yes | Yes | 403 | Yes | 403 | 403 | 403 |
| List sales invoices | Yes | 403 | 403 | 403 | Yes | 403 | 403 | 403 |
| View work order cost | Yes | 403 | 403 | 403 | 403 | Yes | 403 | 403 |
| List users | 403 | 403 | 403 | 403 | 403 | 403 | 403 | 403 |
| Run MRP | 403 | Yes | 403 | 403 | 403 | 403 | 403 | 403 |
| Decide incoming QC | 403 | 403 | 403 | 403 | 403 | 403 | 403 | Yes |
| Approve over-BOM issue | Yes | 403 | 403 | 403 | 403 | Yes | 403 | 403 |
| Report output | 403 | 403 | 403 | 403 | 403 | Yes | Yes | 403 |
| Finalise cost and close | Yes | 403 | 403 | 403 | 403 | Yes | 403 | 403 |
| Create delivery | 403 | 403 | Yes | 403 | 403 | 403 | 403 | 403 |
| Create invoice | 403 | 403 | 403 | 403 | Yes | 403 | 403 | 403 |

**Permissions on the interface.** On the VietWood deployment, the team signed in with each of the eight role accounts in a separate browser session and recorded what each role could see and do, including the visibility of sales and purchase prices. In the price columns, "Shown" means the role opened the sales order (or purchase order) and saw the unit price; "Hidden" means the role could open the order but the price field was not displayed; "No access" means the order screen itself was refused to the role:

Table: Interface permission matrix on VietWood
| Role | Main workflow observed | Route or action denied | Sales price | Purchase price |
|---|---|---|---|---|
| Plant Director | Opened material issues; rejected an over-BOM request as reviewer | Audit log | Shown | Shown |
| Production Planner | Had the "Run commercial MRP" button; opened purchase orders | BUY conversion (TC-24) | Hidden | Shown |
| Storekeeper | Opened inventory lots; created a supplemental issue and could only cancel it | Approve/Reject absent; incoming QC | Hidden | Shown |
| Purchasing Officer | Created a draft purchase order | Finished-goods QC | No access | Shown |
| Sales Officer | Opened sales orders and edited an existing draft; creating a new draft was disabled (see below) | Material issues, purchase orders | Shown | No access |
| Production Supervisor | Opened production receipts | Sales and purchase orders | No access | No access |
| Production Worker | Opened work orders | Material issues, audit log | No access | No access |
| QC Inspector | Opened both QC screens; saved a pending incoming QC decision | Sales orders | No access | Shown |

In the retest on the hosted VietWood system, the Binh Duong Sales Officer could open draft SO-000009 for editing; the customer field was locked and item choices were available. Create draft was disabled because the deployed backend allowed the company customer list to be read only with company-level access, while this account is scoped to the Binh Duong plant. The backend has since corrected this rule so that a plant-scoped user can read the customers of the plant's company; the correction is covered by automated tests and was checked against a local copy of the VietWood data, where the same account read the customer list and was still refused the order of the other plant. A retest of order creation on the hosted system is pending (Section 4.11).

>> TODO (12a): Sau khi BE deploy bản sửa quyền đọc khách hàng (FX-1130) lên Render, FE kiểm lại tạo và confirm đơn mới bằng tài khoản Sales Binh Duong, rồi cập nhật đoạn trên, ô Sales Officer trong bảng và dòng hạn chế ở 4.11.

**Language and layout.** Create and edit controls were reachable in the desktop English and tablet Vietnamese layouts, and entered values were kept after a validation error (TC-30).

## Expert and User Evaluation

No evaluation by a business expert or by users outside the team was carried out in Capstone Project 3. The system was verified by the team through requirement-based test cases, automated tests and measurements. An evaluation by a domain expert using the form in Appendix A.4 is the first condition for a pilot (Section 5.3).

## Achievement of Objectives

Table: Achievement of objectives
| Objective | Acceptance criterion (summary) | Result | Where shown |
|---|---|---|---|
| O1 Closed-loop replenishment | BUY → purchase order, in parts, no duplicates; a re-run counts open purchase quantity | Achieved | TC-04, TC-05; Section 4.3.1 |
| O2 Quality gates | Held, rejected and expired stock never available; inspection by quantity | Achieved | TC-07, TC-13, TC-25; exception cases in 4.5; backend re-test of the MRP defect, 17 of 17 checks (4.5) |
| O3 Capacity review | Overload shown before release; manual adjustment recalculated | Achieved | TC-08, TC-09 |
| O4 Traceability | Delivery → finished lot → receipt → work order → issue → raw lot → goods receipt | Achieved | TC-23; Section 4.4 |
| O5 Partial order-to-cash | Invoice ≤ delivered; payment ≤ outstanding; partial = single amount | Achieved | TC-14 – TC-18; Section 4.4 |
| O6 Cost and close | Plan/actual/variance by element; hand calculation matches; checklist blocks closing | Achieved | TC-19, TC-20, TC-28; WO-0001 (3.7.3) |
| O7 Access and integrity | Every tested unauthorised API call refused; no duplicate on resubmission; logged-out session unusable | Achieved | API permission matrix, 192 of 192 calls as expected (4.7); TC-04, TC-24, TC-27 |
| O8 Software quality | All automated tests pass, CI green; NFR-04 targets met | Partially achieved | All suites pass and every server target is met; 2 of 3 screen-load targets met (sales order detail 1,135.5 ms against 1,000 ms) |

## Business and Engineering Discussion

### Production, Delivery, Billing and Collection as Separate Progress

Production progress answers how much accepted output the workshop has made for the order; delivery answers how much has been shipped; billing and collection have their own balances. In a simulated order of 20 chairs, 10 came from existing stock and 10 from new production: the order showed 20 delivered while its production-quality progress was 10. Keeping the four figures separate is what allows sales staff to say how much remains to be delivered, invoiced and collected (Problem P3).

### Quality Hold as Availability Semantics on Both Purchase and Production Sides

A receipt records the physical arrival of purchased goods or manufactured output; inspection changes the quantity that later processes may use [10]. Because the same availability rule is applied in planning, reservation, issue and delivery, staff can always explain why the stock on hand differs from the stock that is currently usable, and the defect in TC-03 showed that pending-QC supply has to be reported to the planner even though it is not counted.

### Management Costing versus Inventory Valuation

What the number is: the cost of a work order is the material quantity and working time actually recorded, valued at the standard prices and hourly rates frozen at release. Changing a standard price later does not change the cost of an earlier order.

Table: What management cost is used for and not used for
| Used for | Not used for |
|---|---|
| Seeing which work orders deviate from standard and whether the deviation is in material, labour or overhead | The inventory balance in the financial statements |
| Feedback to quotations and to standards (BOMs, routings, hourly rates) | Cost of goods sold in the accounting ledger or tax returns |
| Reconciliation before closing a work order | Valuing lots by weighted average or FIFO |

Why this is acceptable within the scope: IAS 2 allows standard costs to be used for measuring inventory cost when the results approximate actual cost and the standards are reviewed regularly [11]. OmniPlant has neither a periodic review process nor a link to the accounting ledger, so this report does not claim IAS 2 compliance; IAS 2 is cited only to show that standard costing is an established method. For example, WO-0001 (10 chairs) planned VND 5,305,138.89 and recorded VND 6,195,000, a variance of +VND 889,861.11, of which material contributed 0, labour +650,208.33 and overhead +239,652.78; the deviation lies in working time above standard, not in material. Upgrade path: a weighted-average inventory valuation ledger is future work (5.2); once it exists, the difference between standard and average prices becomes a purchase price variance line.

### ERP Execution without MES

Work orders and operation records keep reported input, output, time and material sources; the workflow relies on operator entries and document controls. ISA-95 draws the boundary between enterprise planning and manufacturing operations management [9]. The evaluated system does not read equipment signals or reconcile them with operator entries automatically.

### Readiness for a Pilot

The exercised workflows provide a basis for a supervised pilot with validated master data and role assignments. A pilot should include the exception cases of Section 4.5, real stock provenance and reconciliation with external accounting records. The report does not claim that the system has been operated in a real factory.

## Known Limitations

- There is no inventory or WIP valuation ledger; closing a work order is blocked when its finished goods share the output warehouse with other stock of the same item (Section 3.7.3). In a real plant that repeatedly produces the same item into one finished-goods warehouse, most work orders could not be closed with a finalised cost; a pilot would need either a separate output location per work order or the valuation ledger listed as future work (Section 5.2).
- Invoices are not statutory e-invoices; there are no supplier payables.
- Scheduling only warns about overload; quality control has no inspection plans, measurements or corrective actions; serial numbers are not exposed in the interface; BOM quantities are limited to six decimal places.
- MRP runs synchronously: 6.0 s at 1,000 items; larger data and concurrent load were not measured.
- For the Production Supervisor role, "the creator does not approve a production receipt" is a procedural rule, not a system check.
- Unit-test coverage of delivery and invoicing is low (they rely on integration tests), and frontend coverage was measured only for selected files.
- Reopening a sales order detail took 1,135.5 ms on the interface, above the 1,000 ms target.
- A plant-scoped Sales Officer account could not create new orders on the hosted system; the backend correction that lets it read the company customer list has yet to be re-tested there.
- All verification used simulated data, and no users outside the team evaluated the system.
