# CONCLUSION AND FUTURE WORKS

## Conclusion

Capstone Project 3 turned the production loop of Capstone 2 into a closed operating chain for a small make-to-order furniture factory: confirmed sales demand drives MRP; shortages become purchase orders whose open quantities count as scheduled supply; purchased and manufactured goods wait on quality hold until inspection; work orders are released only with their material reserved; and delivery, invoicing and collection are recorded in parts as separate progress figures, while each work order's cost is explained against standards frozen at release.

Within the tested scope, all eight objectives were assessed (Section 4.9): seven were achieved and the software-quality objective was partially achieved. All 30 requirement-based test cases passed after one defect was found, fixed and re-verified; 2,419 backend unit tests, 376 integration tests and 953 frontend tests passed; every unauthorised API call in a 192-cell role matrix was refused; and every server performance target was met, including a six-second MRP run at 1,000 items. One screen-load target was missed, and no users outside the team evaluated the system. The conclusions therefore apply to simulated data and the scenarios exercised in Chapter 4.

## Future Works

- An inventory and WIP valuation ledger (weighted average), turning the difference between standard and actual prices into a purchase price variance.
- Integration with statutory electronic invoicing [13]; supplier payables and payments; returns and credit notes.
- A quality module with inspection plans, measured characteristics and corrective actions [10].
- MES integration and OEE following the ISA-95 boundary [9]; finite-capacity scheduling.
- Background MRP runs for much larger data, and performance tests with concurrent users.
- Fractional-ratio BOMs and serial-number tracking in the interface.

## Conditions for a Pilot Deployment

Before claiming any operational benefit, a pilot in a real workshop should first obtain an evaluation by a business expert using the form in Appendix A.4, then prepare validated master data (items, BOM and routing revisions, item–warehouse settings), approved role assignments, role-based operator training and an internal owner with management backing [3]. Opening stock and the boundary with accounting must be reconciled before closing work orders on real transactions. The pilot should measure baseline and pilot values for planning time, the number of material shortages and on-time delivery, so that any effect of the system can be stated with evidence rather than assumed.

## Operational State Reference

The document states and transitions are defined in Section 3.7.1. Operational reviews should read a document's state together with its receipt, quality, delivery or payment details, depending on the decision being made.

@@REFERENCES
@@REF [1] Viet Nam News, "Forestry exports set a record of $17.3 billion," 25 Dec. 2024. [Online]. Available: https://vietnamnews.vn/economy/1689664/forestry-exports-set-a-record-of-17-3-billion.html
@@REF [2] Viet Nam News, "Bình Dương's wood exports top $4.2 billion," 13 Sep. 2024. [Online]. Available: https://vietnamnews.vn/economy/1662926/binh-duong-s-wood-exports-top-4-2-billion.html
@@REF [3] M. Bruhn, S. W. Tan and T. Tran, "Challenges with digital technology adoption by SMEs: A case study from Viet Nam," World Bank Blogs – All About Finance, 20 May 2025.
@@REF [4] J. Walsh, T. Q. Nguyen and T. Hoang, "Digital transformation in Vietnamese SMEs: managerial implications," Journal of Internet and Digital Economics, vol. 3, no. 1/2, pp. 18–32, 2023, doi: 10.1108/JIDE-09-2022-0018.
@@REF [5] M. Haddara and O. Zach, "ERP systems in SMEs: A literature review," in Proc. 44th Hawaii Int. Conf. System Sciences, IEEE, 2011, pp. 1–10, doi: 10.1109/HICSS.2011.191.
@@REF [6] J. Dawson and J. Owens, "ERP non-implementation: A case study of a UK furniture manufacturer," in Proc. TCoB/MEIS (ICEIS 2007), 2007, pp. 52–63, doi: 10.5220/0002426400520063.
@@REF [7] C. A. Ptak and C. Smith, Orlicky's Material Requirements Planning, 3rd ed. New York: McGraw-Hill, 2011.
@@REF [8] F. R. Jacobs, W. L. Berry, D. C. Whybark and T. E. Vollmann, Manufacturing Planning and Control for Supply Chain Management: The CPIM Reference, 2nd ed. New York: McGraw-Hill Education, 2018.
@@REF [9] International Society of Automation, "ISA-95 Standard: Enterprise-Control System Integration." [Online]. Available: https://www.isa.org/standards-and-publications/isa-standards/isa-95-standard
@@REF [10] International Organization for Standardization, ISO 9001:2015 Quality management systems — Requirements, 5th ed. Geneva: ISO, 2015 (withdrawn; revised by ISO 9001:2026).
@@REF [11] IFRS Foundation, IAS 2 Inventories. [Online]. Available: https://www.ifrs.org/issued-standards/list-of-standards/ias-2-inventories/
@@REF [12] S. M. Datar and M. V. Rajan, Horngren's Cost Accounting: A Managerial Emphasis, 17th ed. Pearson, 2021.
@@REF [13] Government of Viet Nam, Decree No. 123/2020/ND-CP on invoices and documents, 19 Oct. 2020.
@@REF [14] European Parliament and Council of the European Union, "Regulation (EU) 2023/1115 of 31 May 2023 on the making available on the Union market and the export from the Union of certain commodities and products associated with deforestation and forest degradation and repealing Regulation (EU) No 995/2010," Official Journal of the European Union, L 150, pp. 206–247, 9 Jun. 2023.
@@REF [15] D. F. Ferraiolo, R. Sandhu, S. Gavrila, D. R. Kuhn and R. Chandramouli, "Proposed NIST standard for role-based access control," ACM Transactions on Information and System Security, vol. 4, no. 3, pp. 224–274, Aug. 2001, doi: 10.1145/501978.501980.
@@REF [16] Joint Task Force, Security and Privacy Controls for Information Systems and Organizations, NIST Special Publication 800-53 Rev. 5 (control AC-5 Separation of Duties), Sep. 2020 (updated 10 Dec. 2020), doi: 10.6028/NIST.SP.800-53r5.
@@REF [17] J. Jena, S. Dalal and D. Tishkin, "The Idempotency-Key HTTP Header Field," IETF Internet-Draft draft-ietf-httpapi-idempotency-key-header-09, work in progress, Nov. 2026.
@@REF [18] Odoo S.A., "Manufacturing — Shop floor," Odoo 18.0 Documentation. [Online]. Available: https://www.odoo.com/documentation/18.0/applications/inventory_and_mrp/manufacturing/shop_floor/shop_floor_overview.html
@@REF [19] Odoo S.A., "Replenishment," Odoo 18.0 Documentation. [Online]. Available: https://www.odoo.com/documentation/18.0/applications/inventory_and_mrp/inventory/warehouses_storage/replenishment.html
@@REF [20] Odoo S.A., "Quality control points," Odoo 18.0 Documentation.
@@REF [21] Frappe Technologies, "Production Plan," ERPNext Documentation.
@@REF [22] Frappe Technologies, "Quality Inspection," ERPNext Documentation.
@@REF [23] Frappe Technologies, "Job Card," ERPNext Documentation.
@@REF [24] Frappe Technologies, "Delivery Note," ERPNext Documentation.
@@REF [25] Frappe Technologies, "Payment Entry," ERPNext Documentation.
@@REF [27] Spring, "Spring Boot Reference Documentation." [Online]. Available: https://docs.spring.io/spring-boot/index.html
@@REF [28] The PostgreSQL Global Development Group, "PostgreSQL 16 Documentation." [Online]. Available: https://www.postgresql.org/docs/16/index.html
@@REF [29] Redis Ltd., "Redis Documentation." [Online]. Available: https://redis.io/docs/
@@REF [30] Redgate, "Flyway Documentation." [Online]. Available: https://documentation.red-gate.com/fd
@@REF [31] Vercel, "Next.js Documentation." [Online]. Available: https://nextjs.org/docs
@@REF [32] TanStack, "TanStack Query Documentation." [Online]. Available: https://tanstack.com/query/latest/docs/framework/react/overview
@@REF [33] ISO/IEC/IEEE 29148:2018, Systems and software engineering — Life cycle processes — Requirements engineering, 2nd ed. Geneva: ISO, 2018.
@@REF [34] ISO/IEC 25010:2023, Systems and software engineering — Systems and software Quality Requirements and Evaluation (SQuaRE) — Product quality model, 2nd ed. Geneva: ISO, 2023.
@@REF [35] ISO/IEC/IEEE 29119-1:2022, Software and systems engineering — Software testing — Part 1: General concepts, 2nd ed. Geneva: ISO, 2022.
@@REF [37] M. Jones, J. Bradley and N. Sakimura, "JSON Web Token (JWT)," RFC 7519, IETF, May 2015. [Online]. Available: https://www.rfc-editor.org/rfc/rfc7519
@@REF [39] U.S. Department of Agriculture, Animal and Plant Health Inspection Service, "Lacey Act Declaration Requirements" and "File a Lacey Act Declaration." [Online]. Available: https://www.aphis.usda.gov/plant-imports/lacey-act
@@REF [40] European Commission, Access2Markets, "Delay until December 2026 and other developments in the implementation of the EUDR Regulation," 28 Jan. 2026. [Online]. Available: https://trade.ec.europa.eu/access-to-markets/en/news/delay-until-december-2026-and-other-developments-implementation-eudr-regulation
@@REF [41] M. G. Attinasi, R. De Stefani, E. Frohm, V. Gunnella, G. Koester, A. Melemenidis and M. Tóth, "The semiconductor shortage and its implication for euro area trade, production and prices," ECB Economic Bulletin, no. 4/2021, Box. [Online]. Available: https://www.ecb.europa.eu/press/economic-bulletin/focus/2021/html/ecb.ebbox202104_06~780de2a8fb.en.html
@@REF [42] European Commission, Directorate-General for Economic and Financial Affairs, "Business and consumer survey results for July 2022," Joint Harmonised EU Programme of Business and Consumer Surveys, 28 Jul. 2022.
@@REF [43] S. Behrens, R. Jain, P. Muller and S. Stargardt (London Economics), Late Payments Research: Estimating the total economic cost of late payments and their impact on the UK economy. Department for Business and Trade and Office of the Small Business Commissioner, Jul. 2025.

>> TODO: Các nguồn chưa đọc được bản gốc khi soát ngày 01/12/2026 — [10] số điều khoản ISO 9001, [11] IAS 2 đoạn 21, [12] lần xuất bản Horngren, [13] Nghị định 123/2020 (và sửa đổi), [17] mốc bản nháp IETF, [29] trang Redis. Nhóm kiểm lại trước khi nộp; nguồn nào không xác minh được thì thay hoặc bỏ câu trích dẫn.

@@APPENDIX

@@APPX A.1. Screen Inventory

Table: Screen inventory by navigation area
| Navigation area | Screens or views |
|---|---|
| User entry | Sign-in, first-time password setup, password reset, account password, dashboard, plant selector |
| Administration | Users and user details, assignments, roles, permissions, access scopes, plants and warehouses, audit log, customers, suppliers, Excel data import |
| Product and production master data | Units of measure, item master and warehouse settings, BOM list and detail, routings and detail, work centers, shifts and calendars |
| Inventory | Stock balance, inventory lots, stock movements, stock transfers |
| Sales and planning | Sales order list and detail, planning runs and run detail, capacity board, production estimation |
| Purchasing | Purchase orders, goods receipts, incoming quality control |
| Production and quality | Work orders and detail, material issues, material returns, execution, WIP, production receipts, finished-goods quality control |
| Commercial fulfilment and cost | Deliveries, sales invoices, customer payments, production costs, work-order close |

@@APPX A.2. Requirements Traceability Matrix

Table: Traceability from problems to objectives, requirements, design, tests and results
| Problem | Objective | Requirement | Design (Ch. 3) | Test cases | Result | Shown in |
|---|---|---|---|---|---|---|
| P3 | O5 | FR-01 Sales order | 3.5.2, 3.7.1 | TC-01, TC-30 | Pass | 4.3.6 |
| P3 | O5 | FR-02 Reservation | 3.5.2 | TC-02 | Pass | 4.3.6 |
| P1, P2 | O1, O2 | FR-03 MRP | 3.5.2, 3.7.3 | TC-03, TC-05, TC-25 | Pass (TC-03 failed on 29 Nov, fixed, passed on 30 Nov) | 4.3.1 |
| P1 | O1 | FR-04 Convert proposals | 3.5.2 | TC-04 | Pass | 4.3.1 |
| P1 | O1 | FR-05 Purchase order life cycle | 3.5.3, 3.7.1 | TC-05, TC-06 | Pass | 4.3.1 |
| P2 | O2 | FR-06 Receipt on HOLD and incoming QC | 3.5.3, 3.7.1, 3.7.2, UC-1 | TC-06, TC-07 | Pass | 4.3.1 |
| P5 | O3 | FR-07 Capacity | 3.5.4 | TC-08, TC-09 | Pass | 4.3.6 |
| P2 | O2 | FR-08 Release gate | 3.5.5, 3.7.1 | TC-10 | Pass | 4.3.2 |
| P2 | O2, O7 | FR-09 Issue by lot, over-BOM approval | 3.5.5, 3.7.1 | TC-10 | Pass | 4.3.2 |
| P2 | O4 | FR-10 Execution, WIP, return | 3.5.5 | TC-11 | Pass | 4.3.2 |
| P2 | O2 | FR-11 Production receipt and QC | 3.5.6, 3.7.1 | TC-12, TC-13 | Pass | 4.3.3 |
| P3 | O5 | FR-12 Partial delivery | 3.5.7, 3.7.2, UC-2 | TC-14, TC-15 | Pass | 4.3.4 |
| P3 | O5 | FR-13 Invoicing | 3.5.7, 3.7.3, UC-2 | TC-16 | Pass | 4.3.4 |
| P3 | O5 | FR-14 Customer payment | 3.5.7, UC-2 | TC-17, TC-18 | Pass | 4.3.4 |
| P4 | O6 | FR-15 Costing and close | 3.5.8, 3.7.2, 3.7.3, UC-3 | TC-19, TC-20, TC-28 | Pass | 4.3.5 |
| — | O7 | FR-16 Excel import | 3.5.1 | TC-21 | Pass | 4.3.6 |
| — | O7 | FR-17 Account activation | 3.5.1, 3.10 | TC-22 | Pass | 4.3.6 |
| P1–P5 | O7 | FR-18 Authorisation | 3.4.1, 3.10 | TC-24; API matrix 192/192 | Pass | 4.7 |
| — | O7 | FR-19 Audit | 3.10 | TC-26 | Pass | 4.3.6 |
| P2, P3 | O4 | FR-20 Traceability | 3.6.10 | TC-23 | Pass | 4.4 |
| — | O7 | NFR-01 Security | 3.10 | TC-27; API matrix | Pass | 4.7 |
| — | O7 | NFR-02 Integrity | 3.9 | TC-04; integration tests | Pass | 4.5, 4.6 |
| P2 | O2 | NFR-03 One availability rule | 3.7.1, 3.9 | TC-25; API regression | Pass | 4.5 |
| — | O8 | NFR-04 Performance | 3.12 | TC-29; server measurements | Server pass; screens 2 of 3 | 4.7 |
| — | O8 | NFR-05 Interaction capability | 3.11 | TC-30 | Pass | 4.7 |
| — | O7 | NFR-06 Accountability | 3.9, 3.10 | TC-26 | Pass | 4.6 |
| — | O8 | NFR-07 Maintainability | 3.2.4 | CI runs, automated suites | Pass | 4.6 |
| P4 | O6 | NFR-08 Accuracy | 3.7.3 | TC-16, TC-19 | Pass | 4.4 |

@@APPX A.3. Test Case Catalogue

Each case starts from an independent or resettable fixture unless a preceding document is required. The first table defines the cases; the second records the outcome of the 29–30 November 2026 acceptance on VietWood.

Table: Test case definitions
| ID | Requirement | Type | Precondition and action | Expected outcome |
|---|---|---|---|---|
| TC-01 | FR-01 | Main | Active customer and item. Create and confirm a priced order with a due date. | The confirmed order shows the same customer, date, quantity and unit price. |
| TC-02 | FR-02 | Main | Confirmed order with eligible finished stock. Reserve part, then release it. | On-hand unchanged; available stock returns to its initial quantity. |
| TC-03 | FR-03 | Main | Confirmed sales line, active multi-level BOM. Run MRP where the finished-goods shortage exceeds available sub-assemblies. | Net MAKE and BUY quantities reconcile; the sub-assembly shortage expands to level-two components. |
| TC-04 | FR-04, NFR-02 | Boundary | Proposals with a known remaining quota. Convert part, retry the identical command, then request above the remainder. | One document per successful request; excess conversion has no effect. |
| TC-05 | FR-03 | Main | Confirm the purchase order generated from a BUY proposal; re-run the same planning scope. | Open purchase supply reduces the uncovered quantity. |
| TC-06 | FR-05, FR-06 | Boundary | Confirmed 20 kg purchase order. Post 12 kg and 8 kg, with an over-receipt attempt before the second. | Over-receipt refused; postings total 20 kg and stay on HOLD before QC. |
| TC-07 | FR-06, NFR-03 | Main | Tracked receipt on HOLD. Accept part, reject part with a reason, leave a balance pending. | Quantity conserved; accepted stock becomes eligible; decisions keep source lineage. |
| TC-08 | FR-07 | Main | Load exceeds available time for a work center. Open the capacity preview. | The center and period show an overload and proposed timing. |
| TC-09 | FR-07 | Main | Editable operation. Save one adjustment and reopen. | The saved window is shown for the operation. |
| TC-10 | FR-08, FR-09 | Exception | Try release with a reservation shortfall; then reserve and send a supplemental issue above the BOM. | Release blocked until ready; the pending issue makes no stock deduction. |
| TC-11 | FR-10 | Main | Released order with issues. Record good, scrap and rework; return unused material. | WIP reconciles issue, consumption, return and output. |
| TC-12 | FR-11 | Boundary | Good output with a known unreceived balance. Try above it, then approve the eligible quantity. | Excess refused; approved quantity posts into HOLD once. |
| TC-13 | FR-11, NFR-03 | Main | Approved tracked receipt. Inspect part as accepted and part as rejected. | Child lots keep parent and receipt references; pending stock stays on HOLD. |
| TC-14 | FR-12 | Main | Order for 10 with eligible output. Post deliveries of 4 and 6. | Delivered 10, remaining 0. |
| TC-15 | FR-12 | Exception | Known remaining quantity. Attempt a greater quantity. | Refused; stock and quota unchanged. |
| TC-16 | FR-13, NFR-08 | Boundary | Posted deliveries. Bill two parts and attempt to bill above the remainder. | Cumulative rounded amount reconciles; over-billing refused. |
| TC-17 | FR-14 | Main | Two posted invoices. Enter one payment with two allocations. | Allocations reconcile; each balance falls by its allocation. |
| TC-18 | FR-14 | Exception | Posted invoice with an outstanding balance. Allocate more than it. | Refused; balances unchanged. |
| TC-19 | FR-15 | Main | Reconciled work order with a captured baseline. Recompute cost and finalise. | Cost and variance match the calculation; the order is CLOSED. |
| TC-20 | FR-15 | Exception | Completed order with pending QC, unused material or mixed stock. Attempt close. | The checklist names the blocking condition; the order stays open. |
| TC-21 | FR-16 | Boundary | Invalid and valid Excel templates. Preview both, commit the valid one. | No write for the invalid batch; valid records exist once. |
| TC-22 | FR-17, NFR-01 | Main | Invited account. Complete emailed activation and sign in. | Account active; the used code cannot be reused. |
| TC-23 | FR-20 | Main | Tracked incoming lot feeds a work order that supplies a tracked shipment. Trace back. | Delivery, output, issue source, accepted lot and receipt reconcile. |
| TC-24 | FR-18 | Exception | User lacks the action or plant grant. Open a protected record and attempt the action. | Read or write denied; no change recorded. |
| TC-25 | NFR-03 | Exception | Held, rejected and expired tracked stock. Check planning; try reserve, issue and delivery. | The same ineligible quantity is excluded everywhere. |
| TC-26 | FR-19, NFR-06 | Main | Post a document with auditing enabled. Open its audit entry. | Actor, time, action and document reference shown. |
| TC-27 | NFR-01 | Exception | Use a revoked session after logout. | Request denied; no change. |
| TC-28 | FR-15, NFR-02 | Exception | Capture a cost preview, change a source, attempt to finalise with the stale preview. | Refused; the order stays open. |
| TC-29 | NFR-04 | Measurement | Reopen sales order detail; reload the work order list and MRP run detail with a defined marker. | Sample count and median reported under stated conditions. |
| TC-30 | NFR-05 | Interaction | Open a workflow in both languages on desktop and tablet; submit an error, correct and retry. | Controls reachable; input survives; the corrected operation succeeds. |

Table: Test case outcomes (29–30 November 2026)
| ID | Observed outcome | Verdict | Evidence |
|---|---|---|---|
| TC-01 | Confirmed order kept the customer, due date and 10 chairs at VND 900,000 | PASS | SO-000001 |
| TC-02 | One unit reserved and released; on-hand stayed 10, availability back from 9 to 10 | PASS | CHAIR-L001, SO-000001 |
| TC-03 | 20-table run completed on retest; a 21-table run produced level-two panel and paint requirements | PASS | RUN-B89DC3A8, RUN-235E6B30, FE-13 |
| TC-04 | Above-quota conversion blocked; two identical commands returned one purchase order and reduced the quota once (41 → 40) | PASS | PO-MRP-FDA8B7B9 |
| TC-05 | Open supply of four cartons reduced the net requirement from 45 to 41 | PASS | RUN-260BF8B4 |
| TC-06 | Posted 12 and 8 kg; 9 kg blocked against a remaining 8 kg | PASS | PO-000001, GR-000003, GR-000004 |
| TC-07 | 12 kg split into 8 accepted, 2 rejected, 2 pending; derived lots linked | PASS | GR-000003 |
| TC-08 | Load 12,150 min against 8,160 min available: overload 3,990 min | PASS | Sanding and Painting Line preview |
| TC-09 | Packing moved to 11:15; the 11:15–11:37:30 interval reappeared after reload | PASS | MRP-F62B4C80C077 |
| TC-10 | Release blocked until 100% reserved; supplemental issue pending; availability stayed 36 after rejection | PASS | MI-A770582E, MI-78A525C0 |
| TC-11 | Rework cleared one pending unit; nine good units and four returned lines reconciled | PASS | PE-ED9271E6, PE-EA7DB727, MR-2A73F583 |
| TC-12 | Quantity 10 exceeded the limit; 9 approved and pending QC | PASS | PR-D738E7EF |
| TC-13 | Approved 9 split into 7 accepted, 1 rejected, 1 held, with child lots | PASS | PR-D738E7EF |
| TC-14 | Deliveries of 4 and 6; 10 delivered, 0 remaining | PASS | DN-000004, DN-000005 |
| TC-15 | Stock 12, order limit 10; 11 disabled saving | PASS | SO-000006 |
| TC-16 | Quantity 5 refused against 4 delivered; two invoices totalled VND 6,300,000 for seven chairs | PASS | INV-000001, INV-000002 |
| TC-17 | One VND 6,300,000 payment settled both invoices | PASS | PAY-000001 |
| TC-18 | VND 3,600,001 blocked against VND 3,600,000 outstanding | PASS | INV-000001, PAY-000001 |
| TC-19 | Actual cost VND 7,666.67; run finalised and order closed | PASS | WO-CP3-QA-1129-TRACE |
| TC-20 | Pending QC and valuation blocked one fixture; unused WIP alone blocked another until returned | PASS | WO-CP3-QA-WIP-1130, FE-09 – FE-12, FE-18 |
| TC-21 | Blank supplier workbook rejected; valid one-row batch imported once | PASS | DEMO-PARTNER-01 |
| TC-22 | Live email activation and sign-in; reused code returned CODE_USED | PASS | Acceptance record |
| TC-23 | Delivery traced back to the accepted raw-material lot and its receipt | PASS | DN-000003, MI-9AC62E48, GR-000003 |
| TC-24 | Worker denied audit log; Planner denied BUY conversion; cross-plant read denied | PASS | SO-XPLANT-DN, SO-000005, FE-16, FE-17 |
| TC-25 | Expiry label and filter correct; MRP counted 7 kg accepted and excluded expired, held and rejected stock | PASS | RUN-42569B40, FE-14, FE-15 |
| TC-26 | Audit entry showed actor, time, successful posting and payment reference | PASS | PAY-000001 |
| TC-27 | After logout the old session was rejected | PASS | Acceptance record |
| TC-28 | After a QC update the stale preview required review; the order stayed open | PASS | CST-1EDCB6AE |
| TC-29 | Ten observations per action, no timeouts; medians 1,135.5, 1,692.5 and 1,934 ms | PASS | Section 4.7 |
| TC-30 | Zero-quantity error kept the entered values; corrected form saved in both layouts | PASS | SO-000003 |

@@APPX A.4. Expert Evaluation Form

The form is prepared for the first step of a pilot (Section 5.3); no evaluation was carried out in Capstone 3. For each of the ten parts of the business flow — master data; sales order and reservation; MRP; purchasing and incoming QC; capacity and scheduling; execution and WIP; production receipt and finished-goods QC; delivery; invoicing and payment; costing and work-order close — the evaluator scores how well the flow fits the way a make-to-order workshop operates, from 1 (does not fit) to 5 (fits well), and records what is unreasonable or missing and a suggestion. Three general questions close the session: (1) which flow is closest to and which is furthest from real practice; (2) which rule a real workshop would need to relax or tighten (for example, releasing only with 100% of material reserved); (3) what would still be missing for a trial in a workshop. The form records the evaluator's name, position, organisation, date and consent to be named.

@@APPX A.6. End-to-End Demonstration Checklist

1. Confirm the scenario, plant and warehouses, active product records and opening stock; use an isolated output warehouse to demonstrate cost finalisation.
2. Confirm the sales order and record quantity, unit price and due date.
3. Run MRP on the same demand; record the MAKE and BUY proposals.
4. Convert BUY into a purchase order, confirm it, post the receipts and show what becomes available after incoming QC.
5. Plan the work order, review capacity, reserve material and release; record the material issue and operation results.
6. Approve the production receipt and record finished-goods QC; read back the accepted lot.
7. Recompute the cost from recorded consumption and time, review the checklist and close the work order.
8. Post the delivery, invoice the shipped quantity and record the payment; read back delivered, invoiced, paid and outstanding.

@@APPX A.7. Supplementary Screenshots

>> TODO: Chèn ảnh phụ theo mục 4.3 (vd. FE-10, FE-12; danh mục vật tư, chi tiết quy trình, nhập Excel, danh sách đơn bán, trung tâm làm việc, ca/lịch, vai trò, quyền, nhật ký audit), đánh số theo mục 4.3 mà ảnh hỗ trợ.
