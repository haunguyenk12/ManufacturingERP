@@ABSTRACT
OmniPlant is a manufacturing enterprise resource planning (ERP) system designed for a small make-to-order furniture workshop. Capstone Project 3 extends the production loop delivered in Capstone Project 2 into a closed operating chain: confirmed sales demand drives material requirements planning (MRP), shortages become purchase orders, received material waits on quality hold until inspection, work orders are released only when their material is reserved, finished goods pass a second quality gate, and deliveries, invoices and customer payments are recorded in parts. At release, each work order freezes standard material prices and hourly rates, so its actual cost and variance can be explained before the order is closed.

The project makes four design contributions: a single quality-gated availability rule shared by planning, reservation, issue and delivery; separate production, delivery, billing and collection progress for each sales order; an explainable work-order cost; and closed-loop replenishment in which confirmed purchase orders become scheduled supply. The system was verified against 20 functional and 8 non-functional requirements. All 30 requirement-based test cases passed on the demonstration dataset after one server defect found during acceptance was corrected and re-tested. The backend passed 2,419 unit and 376 integration tests, a 192-cell permission matrix refused every unauthorised API call, and MRP completed in a median of 102 ms on the demonstration data and 6.0 s on a generated 1,000-item dataset. One of three screen-load targets was missed. The evaluation uses simulated factory data and has not yet included users outside the team; costing is management costing based on standard prices, not a financial inventory valuation.

@@ACKNOWLEDGEMENT
First and foremost, we would like to express our deepest gratitude to our project supervisor, Mr. Ha Minh Ngoc, for his guidance, continuous support and constructive feedback throughout Capstone Project 3. His reviews of the problem statement, requirements and evaluation plan helped the team turn the Capstone 2 production loop into a complete, verifiable operating chain.

We thank Mr. Tran Phan Thien Phuc of the Industry 4.0 Innovation Centre for the manufacturing perspective that shaped the business scope of OmniPlant.

>> TODO: Nhóm xác nhận câu cảm ơn anh Tran Phan Thien Phuc (CP3 không tổ chức buổi đánh giá chuyên gia theo quyết định 4c); sửa hoặc bỏ nếu không phù hợp.

We are grateful to the faculty members of the School of Computing and Information Technology at Eastern International University for the technical foundation, facilities and academic environment provided throughout the project.

Finally, we thank our families, peers and team members for their patience, motivation and close collaboration during the design, implementation, integration, testing and documentation of OmniPlant.

@@ABBREVIATIONS
| Term | Meaning |
|---|---|
| API | Application Programming Interface |
| AR | Accounts Receivable |
| BOM | Bill of Materials |
| CI | Continuous Integration |
| CRP | Capacity Requirements Planning |
| ERP | Enterprise Resource Planning |
| EUDR | EU Deforestation Regulation (Regulation (EU) 2023/1115) |
| FEFO | First Expired, First Out |
| FG | Finished Good |
| FR | Functional Requirement |
| GRN | Goods Receipt Note |
| ISA-95 | ANSI/ISA-95 Enterprise-Control System Integration standard |
| JWT | JSON Web Token |
| MES | Manufacturing Execution System |
| MoSCoW | Must, Should, Could, Won't prioritisation |
| MRP | Material Requirements Planning |
| MTO | Make to Order |
| NFR | Non-functional Requirement |
| OEE | Overall Equipment Effectiveness |
| PO | Purchase Order |
| QC | Quality Control |
| RBAC | Role-Based Access Control |
| RM | Raw Material |
| ROP | Reorder Point |
| SFG | Semi-finished Good |
| SME | Small and Medium-sized Enterprise |
| SO | Sales Order |
| SoD | Separation of Duties |
| TC | Test Case |
| UOM | Unit of Measure |
| VAT | Value-Added Tax |
| WIP | Work in Progress |
| WO | Work Order |
