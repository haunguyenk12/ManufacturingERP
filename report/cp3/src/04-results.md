# RESULTS AND DISCUSSION

## Implementation Results

In this chapter, "implemented" means that an operational screen and its backing workflow are present and were exercised; the verification column states the observed scope of each result.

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

The results use simulated data for a fictitious company, VietWood Furniture Co., Ltd., with one plant in Binh Duong, five warehouses (raw material, WIP, finished goods, QC and scrap), eight role accounts, twelve items (two finished goods — a dining table and a dining chair —, two semi-finished goods and eight raw materials), four BOMs, four routings, four work centers, two suppliers, two customers and prices in VND. The initial state is: PO-0001 fully received and inspected (GRN-0001); PO-0002 confirmed and not yet received; SO-0001 (5 tables and 20 chairs) confirmed; SO-0002 in draft; WO-0001 (10 chairs) closed with finished lot CHAIR-L001; WO-0002 (5 tables) in progress with 2 of 5 good; paint below its reorder point and cartons below their safety stock.

>> TODO: Chèn hình cây BOM của FG-DINING-TABLE và FG-DINING-CHAIR (chụp màn hình BOM tree trên giao diện VietWood).

Two further data sets answer different questions. The controlled browser run of 7 November 2026 (labelled W02) uses a ten-unit order with a simple BOM of 2 kg of raw material per unit, executed in the Vietnamese interface at 1440 × 900; it reconciles purchase through payment on one chain and is used in Sections 4.3 and 4.4. The VietWood deployment was used for the 29–30 November acceptance run, the retests and the role matrix. Server-side measurements used a copy of the VietWood dataset in a separate database.

Table: Test environments
| Environment | Use | Details |
|---|---|---|
| Controlled run W02 (7 Nov 2026) | End-to-end chain in 4.3 and 4.4 | Vietnamese interface, 1440 × 900; frontend revision `29cd364` with local changes |
| VietWood deployment (29–30 Nov 2026) | 30 test cases, retests, 8-role interface matrix, screen timing | omniplant.vercel.app, English interface; browser version and deployment revision not recorded |
| Backend test environment (30 Nov 2026) | Automated tests, API permission matrix, server timing, regression | Windows 11, Intel Core i7-13620H, 15.8 GB RAM, JDK 21, PostgreSQL 16.11, migration V101, commit `2048cf4`; VietWood copy in a separate database |

## Results by Business Module

The results are presented in two tiers so that this chapter serves as evidence rather than a gallery of screens. The five Capstone 3 focus modules (4.3.1–4.3.5) each follow the same four steps — business decision, input screen, observed result, reconciling documents — on one document chain: the controlled W02 run starting from sales order SO-000007. The supporting modules are summarised in 4.3.6. The cost example in Section 3.7.3 uses WO-0001 from VietWood.

### Plan-to-Procure and Incoming QC

**Decision:** what must be made and bought, and whether received goods may be used. The ten-unit order SO-000007 (VND 100,000 per unit) was confirmed. MRP run RUN-5F9D784C proposed MAKE 10 and BUY 20 kg (10 units × 2 kg). The BUY proposal became purchase order PO-MRP-AC79F648, which was received in two parts, 12 kg (GR-000007) and 8 kg (GR-000008); both receipts went on hold, and incoming inspection released 6 + 6 + 8 kg. This demonstrates contributions C4 (BUY → purchase order) and C1 (receipt on hold, inspection by quantity).

![FE-01 — Sales order SO-000007 confirmed for ten units at VND 100,000 each](OmniPlant-CP3-FE-Nghiem-Thu-2026-11-30/deliverables/OmniPlant-CP3-FE-Evidence-2026-11-30/FE-01-W02-SO-confirmed.jpg){width=15}

![FE-02 — MRP run RUN-5F9D784C proposes ten finished units and 20 kg of material](OmniPlant-CP3-FE-Nghiem-Thu-2026-11-30/deliverables/OmniPlant-CP3-FE-Evidence-2026-11-30/FE-02-W02-mrp.jpg){width=15}

![FE-03 — Goods receipt GR-000007: 12 kg received and awaiting incoming inspection](OmniPlant-CP3-FE-Nghiem-Thu-2026-11-30/deliverables/OmniPlant-CP3-FE-Evidence-2026-11-30/FE-03-W02-GR12-posted-HOLD.jpg){width=15}

![FE-04 — Incoming QC records 8 kg accepted for GR-000008](OmniPlant-CP3-FE-Nghiem-Thu-2026-11-30/deliverables/OmniPlant-CP3-FE-Evidence-2026-11-30/FE-04-W02-QC8-complete.jpg){width=15}

On VietWood, the multi-level case was verified separately: a 21-table order expanded a one-unit tabletop shortage to the level-two components, one wood panel and 0.3 litres of paint (Figure FE-13).

![FE-13 — TC-03: the paint requirement of RUN-235E6B30 shows 0.3 L gross, 16.1 L available and 4.2 L net](OmniPlant-CP3-FE-Nghiem-Thu-2026-11-30/deliverables/OmniPlant-CP3-FE-Evidence-2026-11-30/FE-13-TC03-level-two-paint.jpg){width=6}

### Production Execution and WIP

**Decision:** whether there is enough material to release, and how far production has progressed. Before release the planner reserved the full 20 kg; release then succeeded. Material issue MI-609F3F7C issued 20 kg from the QA raw-material warehouse, and production report PE-26D42902 recorded ten good units, zero scrap and zero rework, consuming the 20 kg.

![FE-05 — The work order shows 20 kg reserved against a 20 kg requirement and its released schedule](OmniPlant-CP3-FE-Nghiem-Thu-2026-11-30/deliverables/OmniPlant-CP3-FE-Evidence-2026-11-30/FE-05-W02-WO-released.jpg){width=15}

![FE-06 — Posted issue MI-609F3F7C references the work order and the raw-material warehouse](OmniPlant-CP3-FE-Nghiem-Thu-2026-11-30/deliverables/OmniPlant-CP3-FE-Evidence-2026-11-30/FE-06-W02-issue20.jpg){width=10}

### Production Receipt and Finished-Goods QC

**Decision:** which finished goods may be sold. Production receipt PR-5430942F was approved for ten units into HOLD and all ten were accepted by inspection; the item in this controlled run was not lot-tracked. On VietWood, an approved receipt of nine chairs was split by inspection into seven accepted, one rejected and one held, each in its own child lot linked to the parent lot (TC-13).

>> TODO: Chèn ảnh phiếu nhập thành phẩm và kết quả QC thành phẩm (vd. PR-D738E7EF với lô con -A1/-R1 trên VietWood); FE chưa có ảnh cho bước này.

### Delivery, Invoicing and Payment

**Decision:** what to deliver, how much to invoice and how much is still to be collected. Two deliveries of 4 and 6 units (DN-000008, DN-000009) were posted; one invoice, INV-000006, billed VND 400,000 and VND 600,000 on two lines; two customer payments (PAY-000007, PAY-000008) settled it in full. This demonstrates contribution C2: the order shows delivered, invoiced and paid as separate figures.

![FE-08 — Invoice INV-000006 shows VND 1,000,000 collected, zero outstanding and both delivery references](OmniPlant-CP3-FE-Nghiem-Thu-2026-11-30/deliverables/OmniPlant-CP3-FE-Evidence-2026-11-30/FE-08-W02-invoice-paid.jpg){width=13}

>> TODO: Chèn thêm ảnh tiến độ bốn chỉ số của đơn bán (fulfillment summary) nếu chụp được.

### Production Costing and Work Order Close

**Decision:** how far the work order deviates from standard, and whether it may be closed. The controlled order consumed 20 kg at the captured VND 1,000 per kg and one recorded hour at VND 6,000 for labour and VND 3,000 for overhead: VND 29,000 in total, or VND 2,900 per unit, with zero variance; the cost was finalised and the order closed. The WO-0001 example in Section 3.7.3 shows a non-zero variance (+VND 889,861.11, all in labour and overhead). On VietWood, work order WO-CP3-QA-WIP-1130 was blocked from closing only by 0.5 kg of unused material; after the material was returned and the preview recalculated, every check passed and the order closed (Section 4.5). This demonstrates contribution C3.

![FE-07 — The costing detail shows the VND 29,000 adjustment](OmniPlant-CP3-FE-Nghiem-Thu-2026-11-30/deliverables/OmniPlant-CP3-FE-Evidence-2026-11-30/FE-07-W02-cost-closed.jpg){width=13}

### Supporting Modules

Table: Supporting modules
| Module | Role in the flow above | Main screen | Supplementary screens (Appendix A.7) |
|---|---|---|---|
| Master data and engineering | Multi-level BOMs and routings used by MRP and work orders | BOM tree of FG-DINING-TABLE | Item master, routing detail, data import |
| Sales order and reservation | Source of demand; reserves available finished goods | Sales order detail | Sales order list |
| Capacity and scheduling | Overload warning before release | Capacity preview | Work centers, shifts and calendars |
| Administration, access control and audit | Who may do what in which plant | User assignment | Roles, permissions, audit log |

>> TODO: Chèn 4 ảnh chính của bảng trên (cây BOM, chi tiết đơn bán, xem trước công suất, gán quyền người dùng) và ảnh phụ vào Phụ lục A.7.

## End-to-End Traceability Reconciliation

The controlled W02 run follows one order through planning, purchasing, production and commercial settlement. All quantities and amounts are simulated.

Table: End-to-end reconciliation of the controlled run (W02, 7 November 2026)
| Stage | Document | Expected | Observed | Match | Evidence |
|---|---|---|---|---|---|
| Sales demand | SO-000007 | 10 units at VND 100,000 | Confirmed for 10 units | Yes | FE-01 |
| Planning | RUN-5F9D784C | MAKE 10 and BUY 10 × 2 = 20 kg | MAKE 10 and BUY 20 kg; both converted into drafts | Yes | FE-02 |
| Purchasing and receipt | PO-MRP-AC79F648, GR-000007, GR-000008 | 12 + 8 = 20 kg received and released by incoming QC | 12 and 8 kg posted; 6 + 6 + 8 kg accepted | Yes | FE-03, FE-04 |
| Production preparation | MRP-9F5A8CE2270D | Reserve 20 kg before release | 20 kg reserved; release succeeded | Yes | FE-05 |
| Execution | MI-609F3F7C, PE-26D42902 | Consume 20 kg, record 10 good units | 20 kg issued and consumed; 10 good, 0 scrap, 0 rework | Yes | FE-06 |
| Finished-goods receipt | PR-5430942F | Approve 10 and release 10 through QC | 10 approved into HOLD and accepted | Yes | QA record |
| Management cost and close | CST-E7559E35 | 20,000 + 6,000 + 3,000 = VND 29,000 (2,900 per unit) | Cost finalised, order closed, variance zero | Yes | FE-07 |
| Delivery | DN-000008, DN-000009 | 4 + 6 = 10 units | Both posted | Yes | QA record |
| Billing | INV-000006 | 10 × 100,000 = VND 1,000,000 | VND 400,000 and 600,000 on two lines | Yes | FE-08 |
| Collection | PAY-000007, PAY-000008 | 400,000 + 600,000 = VND 1,000,000; balance 0 | Both posted; invoice paid in full | Yes | FE-08 |

The controlled run reconciles quantities that are not lot-tracked. A separate VietWood run on 29 November verified a tracked chain backwards from a delivery: delivery DN-000003 issued one unit from accepted lot CP3-QA-1129-TRACE-FG-A1; production receipt PR-3C7D1278 and its quality decision linked that lot to work order WO-CP3-QA-1129-TRACE; material issue MI-9AC62E48 identified source lot CP3-QA-1129-RAW-A-A1, which was created by the incoming inspection of goods receipt GR-000003. The source lot decreased from 8 to 7 kg after the issue (TC-23).

## Requirement-Based Test Results

All 30 test cases of the catalogue in Appendix A.3 passed. The first acceptance round on 29 November recorded 29 passes and one failure; the failure was corrected and the case re-tested on 30 November.

Table: Test results by area
| Area | Test cases | Passed |
|---|---|---:|
| Sales and reservation | TC-01, TC-02, TC-30 | 3/3 |
| Planning and purchasing | TC-03 – TC-07 | 5/5 |
| Capacity | TC-08, TC-09 | 2/2 |
| Execution, receipt and QC | TC-10 – TC-13 | 4/4 |
| Delivery, billing and collection | TC-14 – TC-18 | 5/5 |
| Costing and close | TC-19, TC-20, TC-28 | 3/3 |
| Platform, security and traceability | TC-21 – TC-27 | 7/7 |
| Performance measurement | TC-29 | 1/1 |
| Total | | 30/30 |

**Defect cycle of TC-03.** On 29 November a commercial MRP run for 20 tables returned HTTP 422 on the deployed system. The backend reproduced the scenario on a clean copy of the VietWood data with the build before the fix: the run failed with the same error, and the server log showed a foreign-key violation when the pending-QC supply of a level-two component was written before the requirement line it referred to. The fix writes all requirement lines first. With the fixed build, the same scenario passed 17 of 17 checks (the run completed, all three levels exploded, the five panels waiting for QC were recorded but not counted as available). After deployment, the frontend re-ran TC-03 on VietWood on 30 November and it passed (RUN-B89DC3A8 and RUN-235E6B30). The same regression run showed that an expired lot was excluded from MRP and from delivery sources (available chairs dropped from 10 to 0), which TC-25 confirmed on the interface.

![FE-14 — TC-25: RUN-42569B40 shows 7 kg available and 10 kg pending QC across two sources](OmniPlant-CP3-FE-Nghiem-Thu-2026-11-30/deliverables/OmniPlant-CP3-FE-Evidence-2026-11-30/FE-14-TC25-MRP-eligible-quantity.jpg){width=6}

![FE-15 — TC-25: the Expired filter in the raw-material warehouse returns the expired QA lot](OmniPlant-CP3-FE-Nghiem-Thu-2026-11-30/deliverables/OmniPlant-CP3-FE-Evidence-2026-11-30/FE-15-TC25-Expired-filter.jpg){width=6}

**Exception cases.** All eleven exception cases planned for this section were exercised:

- held and rejected lots are absent from reservation and delivery sources;
- expired lots are excluded from MRP and delivery sources (TC-25 and the API regression);
- an issue above the BOM waits for approval (TC-10), and its requester sees only Cancel while the Director approves or rejects (MI-99CB3049);
- a Worker cannot reach the approval screen, and the API refuses it with 403;
- resubmitting the same command creates one purchase order (TC-04);
- saving an outdated sales order version is refused while the entered values are kept for comparison (SO-000009);
- an account limited to another plant can read its own order and is refused the Binh Duong order (FE-16, FE-17);
- an invoice above the delivered quantity and a payment above the outstanding balance are refused (TC-16, TC-18);
- closing is blocked while unused material remains in WIP (WO-CP3-QA-WIP-1130, FE-09 – FE-12, FE-18);
- a re-run of MRP counts the open purchase order as supply (TC-05).

![FE-16 — TC-24: the Dong Nai Sales session opens its plant's draft order SO-XPLANT-DN](OmniPlant-CP3-FE-Nghiem-Thu-2026-11-30/deliverables/OmniPlant-CP3-FE-Evidence-2026-11-30/FE-16-TC24-Dong-Nai-allowed.jpg){width=14}

![FE-17 — TC-24: the same session sees "Insufficient permissions" for the Binh Duong order SO-000005](OmniPlant-CP3-FE-Nghiem-Thu-2026-11-30/deliverables/OmniPlant-CP3-FE-Evidence-2026-11-30/FE-17-TC24-Binh-Duong-denied.jpg){width=14}

For the closing case, work order WO-CP3-QA-WIP-1130 was completed with one unit accepted by QC and a passing valuation check. With 1 kg issued and 0.5 kg consumed, the checklist showed material reconciliation as the only blocker after preview CST-2CAA7744. Return MR-991371DA moved the remaining 0.5 kg back to its source and invalidated the preview; the new preview CST-8E283FC4 showed VND 1,833.33 with every check passing, and the order was finalised and closed.

![FE-09 — Cost history with the initial preview CST-2CAA7744 before the material return](OmniPlant-CP3-FE-Nghiem-Thu-2026-11-30/deliverables/OmniPlant-CP3-FE-Evidence-2026-11-30/FE-09-WIP-blocked.jpg){width=6}

![FE-11 — The recalculated preview shows VND 1,833.33, including VND 500 of material, after the return](OmniPlant-CP3-FE-Nghiem-Thu-2026-11-30/deliverables/OmniPlant-CP3-FE-Evidence-2026-11-30/FE-11-WIP-ready.jpg){width=6}

![FE-18 — TC-20: WO-CP3-QA-WIP-1130 is Closed, with one unit accepted by QC and none pending](OmniPlant-CP3-FE-Nghiem-Thu-2026-11-30/deliverables/OmniPlant-CP3-FE-Evidence-2026-11-30/FE-18-WIP-final-status.jpg){width=12}

>> TODO: FE-10 (WIP gắn với phiếu cấp MI-0A041AE6) và FE-12 (sổ điều chỉnh giá thành sau khi chốt) có thể đưa vào Phụ lục A.7.

## Automated Test Results

Table: Automated test results
| Suite | Scope | Cases | Passed | Date |
|---|---|---:|---:|---|
| Backend unit | Business rules, validators, permission rules (repositories mocked) | 2,419 | 2,419 | 30 Nov 2026 |
| Backend integration | Real PostgreSQL 16 in a container: queries, all 101 migrations, optimistic locking, end-to-end HTTP flows | 376 | 376 | 30 Nov 2026 |
| Frontend unit and interaction (Vitest) | Application tests across 146 files | 953 | 953 | 29 Nov 2026 |
| Frontend coverage run (Vitest V8) | Three suites over four selected implementation files | 64 | 64 | 30 Nov 2026 |
| Backend CI (GitHub Actions) | Build, unit and integration tests on every push | 10 runs | 8 passed; the last 8 consecutive | 30 Nov 2026 |

The full backend build took 4 minutes 51 seconds. Backend line and branch coverage (JaCoCo) is 84.9% and 70.7% including integration tests, and 75.8% and 63.9% for unit tests alone. Coverage is lowest in invoicing and payments and in delivery (14% and 22% of lines from unit tests alone, 63% and 55% with integration tests), because these modules are mainly verified through HTTP-level integration tests. Frontend coverage was measured only for four selected files (session, stock API and commercial API): 81.68% of lines and 70.55% of branches; the full-application coverage run was stopped because instrumentation made tests time out, so this figure is not a coverage of the whole frontend. The frontend TypeScript and English/Vietnamese key checks passed and a Webpack production build generated all 48 pages; the default Turbopack build did not complete on Windows.

## Non-functional Measurements

**Server response time.** Measured on the backend test environment, one user, client and server on the same machine, median after warm-up runs:

Table: Server response time on the demonstration dataset
| Operation | Data size | Runs | Median | Target |
|---|---|---:|---:|---|
| Run MRP | Demo dataset (12 items, 2 demand lines) | 10 | 102 ms | ≤ 1 s |
| Open MRP run detail | 6 requirement lines | 30 | 32 ms | ≤ 300 ms |
| List work orders | 20 per page | 30 | 43 ms | ≤ 300 ms |
| Open sales order detail | 2 lines | 30 | 39 ms | ≤ 300 ms |
| Post a delivery | 1 line, 1 lot | 8 | 53 ms | ≤ 500 ms |

**MRP on larger data.** Items, BOMs, settings and sales orders were generated through the REST API at three sizes, with three-level BOMs and no stock, so every demand line had to be exploded completely:

Table: MRP run time at increasing data size
| Items (FG / SFG / RM) | BOM lines | Requirement lines per run | Runs | Median | Range |
|---|---:|---:|---:|---:|---|
| 100 (5 / 15 / 80) | 95 | 100 | 5 | 0.5 s | 482 – 556 ms |
| 500 (25 / 75 / 400) | 475 | 500 | 5 | 2.3 s | 2.2 – 2.4 s |
| 1,000 (50 / 150 / 800) | 950 | 1,000 | 5 | 6.0 s | 5.9 – 6.4 s |

Run time grows almost linearly with the number of requirement lines (about 6 ms per line): ten times more data took about twelve times longer. At 1,000 items a planner waits about six seconds for a synchronous run, which meets the ≤ 10 s target and remains usable interactively; much larger data should move MRP to background runs.

**Screen load time.** The frontend owner agreed the targets on 30 November; each operation was measured ten times on VietWood with default browser caching, and the timing includes browser-control overhead:

Table: Screen load time on the VietWood deployment
| Screen and operation | Runs | Median | Target | Result |
|---|---:|---:|---:|---|
| Reopen sales order detail | 10 | 1,135.5 ms | 1,000 ms | Fail |
| Reload work order list | 10 | 1,692.5 ms | 2,500 ms | Pass |
| Reload MRP run detail | 10 | 1,934 ms | 3,000 ms | Pass |

The sales order detail missed its target by 135.5 ms, while the server answers the same request in 39 ms; the gap therefore lies in the browser and network path rather than in the API. The result is reported as measured; the 29 November baseline under different viewport conditions (413.5, 1,625 and 1,982.5 ms) is kept for reference only.

**Permission matrix at the API level.** Eight role accounts called 24 operations (11 reads, 13 writes) directly, bypassing the interface. Expectations were derived from each role's permissions and each operation's server-side rule. All 192 cells matched: 145 unauthorised calls were refused with 403 and 47 authorised calls passed the permission layer, and the database row counts were unchanged before and after the run. A representative subset:

Table: API permission matrix (subset; "Yes" = passed the permission layer, "403" = refused)
| Operation | Director | Planner | Storekeeper | Buyer | Sales | Supervisor | Worker | Inspector |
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

**Permissions on the interface.** On VietWood, eight independent sessions confirmed what each role could see and do, including the visibility of sales and purchase prices:

Table: Interface permission matrix on VietWood (30 November 2026)
| Role | Main workflow observed | Route or action denied | Sales price | Purchase price |
|---|---|---|---|---|
| Director | Opened material issues; rejected an over-BOM request as reviewer | Audit log | Visible | Visible |
| Planner | Run commercial MRP available | BUY conversion (TC-24) | Hidden | Visible |
| Storekeeper | Inventory lots; created a supplemental issue, could only cancel it | Approve/Reject absent; Purchase QC | Hidden | Visible |
| Buyer | Create draft purchase order | Production QC | Denied | Visible |
| Sales | Create draft sales order; edit an existing draft | Material issues, purchase orders | Visible | Denied |
| Supervisor | Production receipts | Sales and purchase orders | Denied | Denied |
| Worker | Work orders | Material issues, audit log | Denied | Denied |
| Inspector | Both QC screens; save a pending incoming QC decision | Sales orders | Denied | Visible |

With the deployed build, the Sales account scoped to one plant could not create a new order because reading the company customer list was refused. The backend has corrected this rule so that a plant-scoped user can read the customers of the plant's company.

>> TODO (12a): Sau khi triển khai bản sửa quyền Sales, FE kiểm lại tạo đơn mới bằng tài khoản Sales rồi cập nhật đoạn trên (hoặc chuyển sang 4.11 nếu chưa triển khai kịp).

**Language and layout.** Create and edit controls were reachable in the desktop English and tablet Vietnamese layouts, and entered values were kept after a validation error (TC-30).

## Expert and User Evaluation

No evaluation by a business expert or by users outside the team was carried out in Capstone 3. The system was verified by the team through requirement-based test cases, automated tests and measurements. An evaluation by a domain expert using the form in Appendix A.4 is the first condition for a pilot (Section 5.3).

## Achievement of Objectives

Table: Achievement of objectives
| Objective | Acceptance criterion (summary) | Result | Evidence |
|---|---|---|---|
| O1 Closed-loop replenishment | BUY → purchase order, in parts, no duplicates; a re-run counts open purchase quantity | Achieved | TC-04, TC-05; open purchase quantity counted as supply in the regression run |
| O2 Quality gates | Held, rejected and expired stock never available; inspection by quantity | Achieved | TC-07, TC-13, TC-25 (re-checked on VietWood); held and rejected lots excluded from reservation and delivery sources; API regression 17/17 |
| O3 Capacity review | Overload shown before release; manual adjustment recalculated | Achieved | TC-08, TC-09 |
| O4 Traceability | Delivery → finished lot → receipt → work order → issue → raw lot → goods receipt | Achieved | TC-23; 4.4 |
| O5 Partial order-to-cash | Invoice ≤ delivered; payment ≤ outstanding; partial = single amount | Achieved | TC-14 – TC-18; 4.4 |
| O6 Cost and close | Plan/actual/variance by element; hand calculation matches; checklist blocks closing | Achieved | TC-19, TC-20, TC-28; WO-0001 (3.7.3) |
| O7 Access and integrity | 100% unauthorised API calls refused; no duplicate on resubmission; logged-out session unusable | Achieved | 192/192 matrix; TC-04, TC-24, TC-27 |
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

- There is no inventory or WIP valuation ledger; closing a work order can be blocked when finished goods of the same item share a warehouse pool with other stock.
- Invoices are not statutory e-invoices; there are no supplier payables.
- Scheduling only warns about overload; quality control has no inspection plans, measurements or corrective actions; serial numbers are not exposed in the interface; BOM quantities are limited to six decimal places.
- MRP runs synchronously: 6.0 s at 1,000 items; larger data and concurrent load were not measured.
- For the Production Supervisor role, "the creator does not approve a production receipt" is a procedural rule, not a system check.
- Unit-test coverage of delivery and invoicing is low (they rely on integration tests), and frontend coverage was measured only for selected files.
- Reopening a sales order detail took 1,135.5 ms on the interface, above the 1,000 ms target.
- A plant-scoped Sales account could not create new orders on the deployed build until the customer-read correction is deployed.
- All verification used simulated data, and no users outside the team evaluated the system.
