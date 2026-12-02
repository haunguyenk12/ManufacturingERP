# CONCLUSION AND FUTURE WORKS

## Conclusion

Capstone Project 3 turned the production loop of Capstone Project 2 into a closed operating chain for a small make-to-order furniture factory: confirmed sales demand drives MRP; shortages become purchase orders whose open quantities count as scheduled supply; purchased and manufactured goods wait on quality hold until inspection; work orders are released only with their material reserved; and delivery, invoicing and collection are recorded in parts as separate progress figures, while each work order's cost is explained against standards frozen at release.

Within the tested scope, all eight objectives were assessed (Section 4.9): seven were achieved and the software-quality objective was partially achieved. All 30 requirement-based test cases passed after one defect was found, fixed and re-verified; all automated backend and frontend tests passed; every unauthorised API call in a 192-cell role matrix was refused; and every server performance target was met, including a six-second MRP run at 1,000 items. One screen-load target was missed, and no users outside the team evaluated the system. The conclusions therefore apply to simulated data and the scenarios exercised in Chapter 4.

## Future Works

- An inventory and WIP valuation ledger (weighted average), turning the difference between standard and actual prices into a purchase price variance.
- Integration with statutory electronic invoicing [13]; supplier payables and payments; returns and credit notes.
- A quality module with inspection plans, measured characteristics and corrective actions [10].
- MES integration and OEE following the ISA-95 boundary [9]; finite-capacity scheduling.
- Background MRP runs for much larger data, and performance tests with concurrent users.
- Fractional-ratio BOMs and serial-number tracking in the interface.

## Conditions for a Pilot Deployment

Before claiming any operational benefit, a pilot in a real workshop should first obtain an evaluation by a business expert using the form in Appendix A.4, then prepare validated master data (items, BOM and routing revisions, item–warehouse settings), approved role assignments, role-based operator training and an internal owner with management backing [3]. Opening stock and the boundary with accounting must be reconciled before closing work orders on real transactions, and the pilot must decide how finished goods are stored so that work orders can be closed with a finalised cost (Section 4.11). Order creation by a plant-scoped Sales Officer must be re-tested on the hosted system after the customer-read correction is deployed. The pilot should measure baseline and pilot values for planning time, the number of material shortages and on-time delivery, so that any effect of the system can be stated with evidence rather than assumed.

@@REFERENCES
@@REF [1] Viet Nam News, "Forestry exports set a record of $17.3 billion," 25 Dec. 2024. [Online]. Available: https://vietnamnews.vn/economy/1689664/forestry-exports-set-a-record-of-17-3-billion.html (accessed Dec. 1, 2026).
@@REF [2] Viet Nam News, "Bình Dương's wood exports top $4.2 billion," 13 Sep. 2024. [Online]. Available: https://vietnamnews.vn/economy/1662926/binh-duong-s-wood-exports-top-4-2-billion.html (accessed Dec. 1, 2026).
@@REF [3] M. Bruhn, S. W. Tan and T. Tran, "Challenges with digital technology adoption by SMEs: A case study from Viet Nam," World Bank Blogs – All About Finance, 20 May 2025. [Online]. Available: https://blogs.worldbank.org/en/allaboutfinance/challenges-with-digital-technology-adoption-by-smes--a-case-stud (accessed Dec. 1, 2026).
@@REF [4] J. Walsh, T. Q. Nguyen and T. Hoang, "Digital transformation in Vietnamese SMEs: managerial implications," Journal of Internet and Digital Economics, vol. 3, no. 1/2, pp. 18–32, 2023, doi: 10.1108/JIDE-09-2022-0018.
@@REF [5] M. Haddara and O. Zach, "ERP systems in SMEs: A literature review," in Proc. 44th Hawaii Int. Conf. System Sciences, IEEE, 2011, pp. 1–10, doi: 10.1109/HICSS.2011.191.
@@REF [6] L. Đan, "Các doanh nghiệp cần nghiêm túc đầu tư hệ thống ERP" [Businesses need to invest seriously in ERP systems], TheLEADER, 13 Jun. 2020. [Online]. Available: https://theleader.vn/cac-doanh-nghiep-can-nghiem-tuc-dau-tu-he-thong-erp-1591008246021.htm (accessed Dec. 1, 2026).
@@REF [7] C. A. Ptak and C. Smith, Orlicky's Material Requirements Planning, 3rd ed. New York: McGraw-Hill, 2011.
@@REF [8] F. R. Jacobs, W. L. Berry, D. C. Whybark and T. E. Vollmann, Manufacturing Planning and Control for Supply Chain Management: The CPIM Reference, 2nd ed. New York: McGraw-Hill Education, 2018.
@@REF [9] International Society of Automation, "ISA-95 Standard: Enterprise-Control System Integration." [Online]. Available: https://www.isa.org/standards-and-publications/isa-standards/isa-95-standard (accessed Dec. 1, 2026).
@@REF [10] International Organization for Standardization, ISO 9001:2015 Quality management systems — Requirements, 5th ed. Geneva: ISO, 2015.
@@REF [11] IFRS Foundation, IAS 2 Inventories. [Online]. Available: https://www.ifrs.org/issued-standards/list-of-standards/ias-2-inventories/ (accessed Dec. 1, 2026).
@@REF [12] S. M. Datar and M. V. Rajan, Horngren's Cost Accounting: A Managerial Emphasis, 17th ed. Pearson, 2021.
@@REF [13] Government of Viet Nam, Decree No. 254/2026/ND-CP on electronic invoices and electronic documents, 30 June 2026, effective 1 July 2026 (replacing Decree No. 123/2020/ND-CP of 19 Oct. 2020 and its amendment, Decree No. 70/2025/ND-CP of 20 Mar. 2025); implemented with Ministry of Finance Circular No. 91/2026/TT-BTC.
@@REF [14] European Parliament and Council of the European Union, "Regulation (EU) 2023/1115 of 31 May 2023 on the making available on the Union market and the export from the Union of certain commodities and products associated with deforestation and forest degradation and repealing Regulation (EU) No 995/2010," Official Journal of the European Union, L 150, pp. 206–247, 9 Jun. 2023.
@@REF [15] D. F. Ferraiolo, R. Sandhu, S. Gavrila, D. R. Kuhn and R. Chandramouli, "Proposed NIST standard for role-based access control," ACM Transactions on Information and System Security, vol. 4, no. 3, pp. 224–274, Aug. 2001, doi: 10.1145/501978.501980.
@@REF [16] Joint Task Force, Security and Privacy Controls for Information Systems and Organizations, NIST Special Publication 800-53 Rev. 5 (control AC-5 Separation of Duties), Sep. 2020 (updated 10 Dec. 2020), doi: 10.6028/NIST.SP.800-53r5.
@@REF [17] J. Jena, S. Dalal and D. Tishkin, "The Idempotency-Key HTTP Header Field," IETF Internet-Draft draft-ietf-httpapi-idempotency-key-header-09, work in progress, 21 Nov. 2026. [Online]. Available: https://datatracker.ietf.org/doc/draft-ietf-httpapi-idempotency-key-header/ (accessed Dec. 1, 2026).
@@REF [18] Odoo S.A., "Manufacturing — Shop floor," Odoo 18.0 Documentation. [Online]. Available: https://www.odoo.com/documentation/18.0/applications/inventory_and_mrp/manufacturing/shop_floor/shop_floor_overview.html (accessed Dec. 1, 2026).
@@REF [19] Odoo S.A., "Replenishment," Odoo 18.0 Documentation. [Online]. Available: https://www.odoo.com/documentation/18.0/applications/inventory_and_mrp/inventory/warehouses_storage/replenishment.html (accessed Dec. 1, 2026).
@@REF [20] Odoo S.A., "Quality control points," Odoo 18.0 Documentation. [Online]. Available: https://www.odoo.com/documentation/18.0/applications/inventory_and_mrp/quality/quality_management/quality_control_points.html (accessed Dec. 1, 2026).
@@REF [21] Frappe Technologies, "Production Plan," ERPNext Documentation. [Online]. Available: https://docs.frappe.io/erpnext/production-plan (accessed Dec. 1, 2026).
@@REF [22] Frappe Technologies, "Quality Inspection," ERPNext Documentation. [Online]. Available: https://docs.frappe.io/erpnext/quality-inspection (accessed Dec. 1, 2026).
@@REF [23] Frappe Technologies, "Job Card," ERPNext Documentation. [Online]. Available: https://docs.frappe.io/erpnext/job-card (accessed Dec. 1, 2026).
@@REF [24] Frappe Technologies, "Delivery Note," ERPNext Documentation. [Online]. Available: https://docs.frappe.io/erpnext/delivery-note (accessed Dec. 1, 2026).
@@REF [25] Frappe Technologies, "Payment Entry," ERPNext Documentation. [Online]. Available: https://docs.frappe.io/erpnext/payment-entry (accessed Dec. 1, 2026).
@@REF [27] Spring, "Spring Boot Reference Documentation." [Online]. Available: https://docs.spring.io/spring-boot/index.html (accessed Dec. 1, 2026).
@@REF [28] The PostgreSQL Global Development Group, "PostgreSQL 16 Documentation." [Online]. Available: https://www.postgresql.org/docs/16/index.html (accessed Dec. 1, 2026).
@@REF [29] Redis Ltd., "Redis Documentation." [Online]. Available: https://redis.io/docs/latest/ (accessed Dec. 1, 2026).
@@REF [30] Redgate, "Flyway Documentation." [Online]. Available: https://documentation.red-gate.com/fd (accessed Dec. 1, 2026).
@@REF [31] Vercel, "Next.js Documentation." [Online]. Available: https://nextjs.org/docs (accessed Dec. 1, 2026).
@@REF [32] TanStack, "TanStack Query Documentation." [Online]. Available: https://tanstack.com/query/latest/docs/framework/react/overview (accessed Dec. 1, 2026).
@@REF [33] ISO/IEC/IEEE 29148:2018, Systems and software engineering — Life cycle processes — Requirements engineering, 2nd ed. Geneva: ISO, 2018.
@@REF [34] ISO/IEC 25010:2023, Systems and software engineering — Systems and software Quality Requirements and Evaluation (SQuaRE) — Product quality model, 2nd ed. Geneva: ISO, 2023.
@@REF [35] ISO/IEC/IEEE 29119-1:2022, Software and systems engineering — Software testing — Part 1: General concepts, 2nd ed. Geneva: ISO, 2022.
@@REF [37] M. Jones, J. Bradley and N. Sakimura, "JSON Web Token (JWT)," RFC 7519, IETF, May 2015. [Online]. Available: https://www.rfc-editor.org/rfc/rfc7519 (accessed Dec. 1, 2026).
@@REF [39] U.S. Department of Agriculture, Animal and Plant Health Inspection Service, "Lacey Act Declaration Requirements." [Online]. Available: https://www.aphis.usda.gov/plant-imports/lacey-act/submit-declaration (accessed Dec. 1, 2026).
@@REF [40] European Commission, Access2Markets, "Delay until December 2026 and other developments in the implementation of the EUDR Regulation," 28 Jan. 2026. [Online]. Available: https://trade.ec.europa.eu/access-to-markets/en/news/delay-until-december-2026-and-other-developments-implementation-eudr-regulation (accessed Dec. 1, 2026).
@@REF [41] National Statistics Office of Viet Nam, Ministry of Finance, "Báo cáo xu hướng sản xuất kinh doanh ngành công nghiệp chế biến, chế tạo và xây dựng quý I và dự báo quý II năm 2026" [Business trends of the manufacturing and construction industries, Q1 2026 and outlook for Q2 2026], Apr. 2026. [Online]. Available: https://www.nso.gov.vn/du-lieu-va-so-lieu-thong-ke/2026/04/bao-cao-xu-huong-san-xuat-kinh-doanh-nganh-cong-nghiep-che-bien-che-tao-va-xay-dung-quy-i-va-du-bao-quy-ii-nam-2026/ (accessed Dec. 1, 2026).
@@REF [43] T. Đạt, "Doanh nghiệp đang khó thu hồi nợ của nhau" [Businesses are struggling to collect debts from one another], VnExpress, 20 Jul. 2022. [Online]. Available: https://vnexpress.net/doanh-nghiep-dang-kho-thu-hoi-no-cua-nhau-4489755.html (accessed Dec. 1, 2026).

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
| P1–P5 | O7 | FR-18 Authorisation | 3.4.1, 3.10 | TC-24; API permission matrix (192/192) | Pass | 4.7 |
| — | O7 | FR-19 Audit | 3.10 | TC-26 | Pass | 4.3.6 |
| P2, P3 | O4 | FR-20 Traceability | 3.6.10 | TC-23 | Pass | 4.4 |
| — | O7 | NFR-01 Security | 3.10 | TC-27; API permission matrix | Pass | 4.7 |
| — | O7 | NFR-02 Integrity | 3.9 | TC-04; integration tests | Pass | 4.5, 4.6 |
| P2 | O2 | NFR-03 One availability rule | 3.7.1, 3.9 | TC-25; backend re-test (4.5) | Pass | 4.5 |
| — | O8 | NFR-04 Performance | 3.12 | TC-29; server measurements | Server pass; screens 2 of 3 | 4.7 |
| — | O8 | NFR-05 Interaction capability | 3.11 | TC-30 | Pass | 4.7 |
| — | O7 | NFR-06 Accountability | 3.9, 3.10 | TC-26 | Pass | 4.6 |
| — | O8 | NFR-07 Maintainability | 3.2.1 | CI runs, automated suites | Pass | 4.6 |
| P4 | O6 | NFR-08 Accuracy | 3.7.3 | TC-16, TC-19 | Pass | 4.4 |

@@APPX A.3. Test Case Catalogue

Each case starts from its own fixture (starting data prepared for the case, which can be reset) unless a preceding document is required. The first table defines the cases; the second records the outcome of the acceptance on the hosted VietWood system. Its last column names the documents involved, by their numbers in the VietWood system (the prefixes are explained in Section 4.2), and the figure of this report that shows the result, where one exists.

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
| TC-20 | FR-15 | Exception | Completed order with pending QC, unused material, or finished goods mixed with other stock of the same item in the output warehouse. Attempt close. | The checklist names the blocking condition; the order stays open. |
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

Table: Test case outcomes
| ID | Observed outcome | Verdict | Documents and figures |
|---|---|---|---|
| TC-01 | Confirmed order kept the customer, due date and 10 chairs at VND 900,000 | PASS | SO-000001 |
| TC-02 | One unit reserved and released; on-hand stayed 10, availability back from 9 to 10 | PASS | CHAIR-L001, SO-000001 |
| TC-03 | 20-table run completed on retest; a 21-table run produced level-two panel and paint requirements | PASS | RUN-B89DC3A8, RUN-235E6B30, Figure FE-37 |
| TC-04 | Above-quota conversion blocked; two identical commands returned one purchase order and reduced the quota once (41 → 40) | PASS | PO-MRP-FDA8B7B9 |
| TC-05 | Open supply of four cartons reduced the net requirement from 45 to 41 | PASS | RUN-260BF8B4 |
| TC-06 | Posted 12 and 8 kg; 9 kg blocked against a remaining 8 kg | PASS | PO-000001, GR-000003, GR-000004 |
| TC-07 | 12 kg split into 8 accepted, 2 rejected, 2 pending; derived lots linked | PASS | GR-000003 |
| TC-08 | Load 12,150 min against 8,160 min available: overload 3,990 min | PASS | Capacity preview of the Sanding and Painting Line |
| TC-09 | Packing moved to 11:15; the 11:15–11:37:30 interval reappeared after reload | PASS | MRP-F62B4C80C077 |
| TC-10 | Release blocked until 100% reserved; supplemental issue pending; availability stayed 36 after rejection | PASS | MI-A770582E, MI-78A525C0 |
| TC-11 | Rework cleared one pending unit; nine good units and four returned lines reconciled | PASS | PE-ED9271E6, PE-EA7DB727, MR-2A73F583 |
| TC-12 | Quantity 10 exceeded the limit; 9 approved and pending QC | PASS | PR-D738E7EF, Figure FE-40 |
| TC-13 | Approved 9 split into 7 accepted, 1 rejected, 1 held, with child lots | PASS | PR-D738E7EF, Figure FE-41 |
| TC-14 | Deliveries of 4 and 6; 10 delivered, 0 remaining | PASS | DN-000004, DN-000005 |
| TC-15 | Stock 12, order limit 10; 11 disabled saving | PASS | SO-000006 |
| TC-16 | Quantity 5 refused against 4 delivered; two invoices totalled VND 6,300,000 for seven chairs | PASS | INV-000001, INV-000002, Figure FE-43 |
| TC-17 | One VND 6,300,000 payment settled both invoices | PASS | PAY-000001, Figure FE-43 |
| TC-18 | VND 3,600,001 blocked against VND 3,600,000 outstanding | PASS | INV-000001, PAY-000001 |
| TC-19 | Actual cost VND 7,666.67; run finalised and order closed | PASS | WO-CP3-QA-1129-TRACE, Figure FE-44 |
| TC-20 | Pending QC and valuation blocked one fixture; unused WIP alone blocked another until returned | PASS | WO-CP3-QA-WIP-1130; Figure FE-53, Figure FE-54, Figure FE-55, Figure FE-56, Figure FE-57, Figure FE-58 |
| TC-21 | Blank supplier workbook rejected; valid one-row batch imported once | PASS | Supplier DEMO-PARTNER-01 |
| TC-22 | Live email activation and sign-in; reused code was refused as already used | PASS | — |
| TC-23 | Delivery traced back to the accepted raw-material lot and its receipt | PASS | DN-000003, MI-9AC62E48, GR-000003 |
| TC-24 | Production Worker denied the audit log; Production Planner denied BUY conversion; the Dong Nai Sales Officer denied the Binh Duong order | PASS | SO-XPLANT-DN, SO-000005, Figure FE-51, Figure FE-52 |
| TC-25 | Expiry label and filter correct; MRP counted 7 kg accepted and excluded expired, held and rejected stock | PASS | RUN-42569B40, Figure FE-48, Figure FE-49, Figure FE-50 |
| TC-26 | Audit entry showed actor, time, successful posting and payment reference | PASS | PAY-000001 |
| TC-27 | After logout the old session was rejected | PASS | — |
| TC-28 | After a QC update the stale preview required review; the order stayed open | PASS | CST-1EDCB6AE |
| TC-29 | Ten observations per action, no timeouts; medians 1,135.5, 1,692.5 and 1,934 ms | PASS | Section 4.7 |
| TC-30 | Zero-quantity error kept the entered values; corrected form saved in both layouts | PASS | SO-000003 |

@@APPX A.4. Expert Evaluation Form

The form is prepared for the first step of a pilot (Section 5.3); no evaluation was carried out in Capstone Project 3. For each of the ten parts of the business flow — master data; sales order and reservation; MRP; purchasing and incoming QC; capacity and scheduling; execution and WIP; production receipt and finished-goods QC; delivery; invoicing and payment; costing and work-order close — the evaluator scores how well the flow fits the way a make-to-order workshop operates, from 1 (does not fit) to 5 (fits well), and records what is unreasonable or missing and a suggestion. Three general questions close the session: (1) which flow is closest to and which is furthest from real practice; (2) which rule a real workshop would need to relax or tighten (for example, releasing only with 100% of material reserved); (3) what would still be missing for a trial in a workshop. The form records the evaluator's name, position, organisation, date and consent to be named.

@@APPX A.5. End-to-End Demonstration Checklist

1. Confirm the scenario, plant and warehouses, active product records and opening stock; for cost finalisation, use an output warehouse that holds no other stock of the finished item (Section 3.7.3).
2. Confirm the sales order and record quantity, unit price and due date.
3. Run MRP on the same demand; record the MAKE and BUY proposals.
4. Convert BUY into a purchase order, confirm it, post the receipts and show what becomes available after incoming QC.
5. Plan the work order, review capacity, reserve material and release; record the material issue and operation results.
6. Approve the production receipt and record finished-goods QC; read back the accepted lot.
7. Recompute the cost from recorded consumption and time, review the checklist and close the work order.
8. Post the delivery, invoice the shipped quantity and record the payment; read back delivered, invoiced, paid and outstanding.

@@APPX A.6. Supplementary Screenshots

![FE-58 — Cost history of WO-CP3-QA-WIP-1130: the first preview CST-2CAA7744 and the finalised run CST-8E283FC4 (Section 4.5, TC-20)](report/cp3/assets/fe-2026-12-02/fe-58.jpg){width=15}

![FE-59 — Item Master shows units, tracking methods and status (Section 4.3.6)](report/cp3/assets/fe-2026-12-02/fe-59.jpg){width=15}

![FE-60 — Routing RT-DINING-TABLE shows two operations, their work centers and operation times (Section 4.3.6)](report/cp3/assets/fe-2026-12-02/fe-60.jpg){width=15}

![FE-61 — Excel import for the item catalog provides a template, an example and a review step (Section 4.3.6)](report/cp3/assets/fe-2026-12-02/fe-61.jpg){width=15}

![FE-62 — Sales order list shows the available filters and order statuses (Section 4.3.6)](report/cp3/assets/fe-2026-12-02/fe-62.jpg){width=15}

![FE-63 — VietWood work centers and their assigned work calendar (Section 4.3.6)](report/cp3/assets/fe-2026-12-02/fe-63.jpg){width=15}

![FE-64 — Day shift shows 480 working minutes and a lunch break (Section 4.3.6)](report/cp3/assets/fe-2026-12-02/fe-64.jpg){width=15}

![FE-65 — Work calendar CAL-MON-SAT assigns the day shift from Monday through Saturday (Section 4.3.6)](report/cp3/assets/fe-2026-12-02/fe-65.jpg){width=15}

![FE-66 — Administration lists system and custom roles and their status (Section 4.3.6)](report/cp3/assets/fe-2026-12-02/fe-66.jpg){width=15}

![FE-67 — The permission catalog groups actions by business area (Section 4.3.6)](report/cp3/assets/fe-2026-12-02/fe-67.jpg){width=15}

![FE-68 — Work-order audit entries show the actor, event, outcome and trace ID for the WIP case (Section 4.3.6)](report/cp3/assets/fe-2026-12-02/fe-68.jpg){width=15}
