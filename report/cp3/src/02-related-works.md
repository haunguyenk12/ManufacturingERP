# RELATED WORKS

## Business Foundations

This section states the business practices OmniPlant is checked against and where each is applied.

**Material requirements planning and production planning.** MRP converts end-item demand into component requirements by exploding multi-level bills of materials, then nets available inventory and scheduled receipts before recommending new supply; safety stock and capacity checks complete the planning cycle [7][8]. OmniPlant applies this to confirmed sales demand: it explodes the BOM level by level, counts open purchase and work orders as scheduled supply, adds the safety-stock target once per stock pool and compares planned operation time with the working time of each work center.

**The ERP–MES boundary of ISA-95.** The ISA-95 enterprise-control model separates business planning and logistics (Level 4) from manufacturing operations management (Level 3) and focuses on the interface between them [9]. OmniPlant sits at Level 4: production quantities and times are entered by operators, and machine signals are outside its design.

**Quality release and traceability.** ISO 9001:2015 requires control of externally provided products, identification and traceability of outputs, planned arrangements before products are released, and control of nonconforming outputs (clauses 8.4, 8.5.2, 8.6 and 8.7) [10]. OmniPlant applies this by holding received and produced quantities before inspection, recording who releases them, segregating rejected quantities with a reason and keeping parent–child lot links for backward tracing.

>> TODO: ISO 9001:2015 đã bị thu hồi và thay bằng ISO 9001:2026 (theo trang iso.org đọc ngày 01/12/2026). Nhóm kiểm lại tên các điều 8.4, 8.5.2, 8.6, 8.7 trên bản xem trước của ISO (phải đồng ý điều khoản sử dụng) và quyết định giữ bản 2015 hay chuyển sang 2026.

**Standard costing and variance analysis.** Standard costs provide a stable baseline for comparing execution with plan, and variance analysis separates the causes of a difference [12]. IAS 2 permits the standard cost method for measuring inventory cost when the results approximate actual cost and the standards are reviewed regularly [11]. OmniPlant uses captured standards only for management analysis of each work order; it does not claim to meet IAS 2 or replace the accounting inventory ledger.

>> TODO: Kiểm lại nội dung IAS 2 đoạn 21 (trang ifrs.org cần đăng nhập để đọc toàn văn) và năm/lần xuất bản của sách Horngren [12] trước khi nộp.

**Electronic invoices.** In Viet Nam, invoices and records are governed by Decree No. 123/2020/ND-CP, and electronic invoices have been mandatory since 1 July 2022 [13]. Invoices in OmniPlant are internal commercial documents, not statutory invoices; issuing and reporting e-invoices belongs to a separate financial process.

>> TODO: Xác minh lại Nghị định 123/2020/NĐ-CP và văn bản sửa đổi (bản thảo FE ghi Nghị định 70/2025/NĐ-CP) trên cổng văn bản Chính phủ; trang thư viện pháp luật chặn truy cập tự động.

**Role-based access control and separation of duties.** RBAC relates users, roles and permissions [15]; separation of duties divides business functions among different individuals or roles to reduce the risk of abuse of authorised privileges (NIST SP 800-53, control AC-5) [16]. OmniPlant assigns roles within an organisational scope and checks each document action against the role's permissions on the server.

**Traceability required by export markets.** For goods imported into the United States, a Lacey Act declaration states the plant's genus and species, value, quantity and country of harvest, and its enforcement phase now covers products such as furniture [39]. For the European Union, Regulation (EU) 2023/1115 requires due diligence on covered wood products [14], with application dates of 30 December 2026 for large operators and 30 June 2027 for micro and small enterprises [40]. OmniPlant provides the internal chain from material lot to work order, finished-goods lot and delivery (FR-20); the declarations and due-diligence statements are outside the system.

## Enterprise Cases and Derived Requirements

Table: Enterprise cases and the requirements derived from them
| Case | Source and scope | Recorded problem | Decision the business needed | Derived requirement |
|---|---|---|---|---|
| ERP adoption programme for Vietnamese SMEs (randomised study, 605 firms) | World Bank [3] | Nearly 80% used the platform after training but only about 35% after about 18 months; firms lacked time and staff and needed an internal champion with management backing. | Give each role a clear entry point and reduce data preparation. | Role-specific screens, Excel import of master data, documents with explicit states (FR-16, FR-18, NFR-05) |
| UK make-to-order furniture manufacturer abandons its ERP project (2006) | Conference case study [6] | The selected system did not fit make-to-order production (weak product configuration, a vendor focused on service businesses), processes were duplicated across departments, and management support was lost. | Establish a coherent production process before broadening software scope. | Versioned multi-level BOMs and routings; processes as stateful documents; a narrow scope with clear boundaries (FR-03, FR-08) |
| Digital transformation in Vietnamese SMEs (12 interviews, qualitative) | Journal article [4] | Managers hold several roles, resources are scarce and firms are risk-averse. | Make errors recoverable within the same task and retries safe. | Keep entered data after a failed command; protect against duplicate submission when the network fails (NFR-02, NFR-05) |

The literature review of ERP in SMEs [5] frames these cases: SMEs differ from large enterprises in the resources they can spend on selecting, configuring and sustaining an ERP system, which is why the cases above emphasise fit and simplicity over breadth. The EU regulation [14] is treated in Section 2.1 as a market requirement rather than an enterprise case.

## Existing Systems as Design References

Existing ERP systems are used here as reference patterns for individual business steps, not as competitors to be compared feature by feature.

**ERPNext** documents production plans generated from sales orders together with the material to purchase [21], operation-level job cards that record actual time and quantities [23], quality inspections at incoming, in-process and outgoing stages [22], delivery notes created from confirmed sales orders [24] and payment entries that settle several invoices at once [25].

**Odoo** documents quality control points attached to operation types such as receipts and manufacturing [20], replenishment strategies based on reordering rules and make-to-order [19], and a shop-floor view for work centers [18].

Large suites such as SAP S/4HANA cover these steps for enterprises with far broader process and configuration scope; they are mentioned for positioning only and are not used as a reference pattern below.

## Reference Patterns Adopted and Simplified

Table: Reference patterns adopted and deliberately simplified
| Business step | Reference pattern | How OmniPlant adopts it | Deliberate simplification and reason |
|---|---|---|---|
| Plan from sales demand | ERPNext Production Plan [21] | MRP runs on confirmed sales order lines; BUY proposals become draft purchase orders | No separate purchase requisition step in the approved scope |
| Replenish stock | Odoo reordering rules, make-to-order [19] | Safety-stock target in netting; reorder-point warning | No automatic purchase order; the planner confirms each proposal |
| Inspect incoming goods | Odoo quality control points on receipts [20]; ERPNext incoming inspection [22] | Receipts post to HOLD; inspection by quantity in several passes, splitting child lots | No inspection plans, measured characteristics or sampling |
| Record shop-floor actuals | ERPNext Job Card [23]; Odoo shop floor [18] | Good, scrap and rework quantities and time per operation | Manual entry, no machine data (ERP Level 4 [9]) |
| Release finished goods | ERPNext in-process and outgoing inspection [22] | Approve receipt → HOLD → inspection → AVAILABLE | Approval and inspection belong to two different roles |
| Deliver | ERPNext Delivery Note [24] | Partial delivery from AVAILABLE stock allocated to the order | No picking, packing or shipping documents |
| Collect payment | ERPNext Payment Entry [25] | One customer payment allocated to several invoices | No general-ledger posting |
| Cost a work order | Standard costing and variance [12] | Standard prices captured at release; variance by material, labour and overhead | No inventory valuation (see 4.10.3) |

## Identified Gap and Design Position

The gap is not a lack of ERP software but the cost of configuring and sustaining a general-purpose suite in a small workshop [3][5][6]. OmniPlant's position is to follow the patterns of the systems above while keeping fewer concepts and explicit rules: which stock may be used, when a work order may be released, who approves a receipt, how quality affects availability, and how production, delivery, billing and collection are kept apart. This is a design intent, tested in Chapter 4 through test cases; the report does not claim that OmniPlant is better, cheaper or easier to use than these systems, because no such comparison was measured.
