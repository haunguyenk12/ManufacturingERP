# Manufacturing ERP ERD — DBML by Module

These DBML files reflect the PostgreSQL `public` schema after Flyway V101 (`add stock movement on hand snapshots`), regenerated on 2026-11-30 (`RP-1`). The 94 business tables are assigned exactly once across eight modules. The previous generation (V65, 62 tables, six modules) is in git history.

## Modules

| File | Scope | Owned tables |
|---|---|---:|
| `01-system-administration-integration.dbml` | Users, organization, RBAC, audit (with outbox), password challenges, and data import | 19 |
| `02-product-production-master-data.dbml` | UOM, items, BOM, routing (with operation predecessors), work centers, shifts, calendars, and standard cost | 14 |
| `03-sales-planning.dbml` | Customers, sales orders and price events, planning demand, MRP, requirements, pending-QC supply, and supply suggestions | 12 |
| `04-purchasing.dbml` | Suppliers, purchase requisitions, purchase orders, goods receipts, and incoming quality decisions | 10 |
| `05-inventory-warehouse.dbml` | Lots, serial numbers, warehouse settings, balances, movements, and stock transfers | 7 |
| `06-manufacturing-execution-quality.dbml` | Work orders, operations, material issue and return, WIP, production execution, production receipts, and output quality | 19 |
| `07-delivery-billing.dbml` | Deliveries, sales invoices, customer payments, and payment allocations | 6 |
| `08-production-costing.dbml` | Cost rates, the cost baseline frozen at release, cost runs, value-only adjustments, and accumulated cost | 7 |

The three modules added in Capstone 3 are covered by `04-purchasing.dbml` (purchasing and incoming quality), `07-delivery-billing.dbml`, and `08-production-costing.dbml`.

## Rendered diagrams for the report

`docs/erd/png/` holds SVG + PNG renderings of the three Capstone 3 modules (`04-purchasing`, `07-delivery-billing`,
`08-production-costing`), drawn by `scripts/report-capstone3/render_erd.py` from the DBML files above. No external service is used:
the script builds the SVG itself, then takes the PNG with headless Chrome/Edge.

- Only the module's own tables are drawn.
- A foreign key to another module's table appears as a `→ table` label next to the column, not as a line.
- The five audit columns of each table are collapsed into one note.

Re-render after regenerating the DBML:

```bash
python scripts/report-capstone3/render_erd.py 04-purchasing 07-delivery-billing 08-production-costing
```

## Using the files on dbdiagram.io

1. Open [dbdiagram.io](https://dbdiagram.io/).
2. Create a new diagram.
3. Copy the content of one `.dbml` file into the DBML editor.
4. Repeat in a separate diagram for each module.

Every file is independently parseable. A table marked `External reference table` is a relationship-only stub containing the referenced key columns. Its complete definition belongs to another module.

`Ref` statements represent physical PostgreSQL foreign keys. Polymorphic identifiers such as `reference_id`, `resource_id`, or `converted_reference_id` are documented with notes and are not presented as physical foreign keys.

The files include current columns, PostgreSQL data types, nullability, defaults, primary keys, unique constraints, check constraints, delete actions, and foreign-key cardinality.

## Regeneration

The generator is located at `scripts/generate-dbml-erd.js`. It reads schema metadata from the running `erp-postgres` container (database `manufacturing_erp`, or the one named by `ERD_DB`) and fails if any current business table is missing from, duplicated across, or unknown to the module map. It prints a JSON object whose `files` map holds the content of each `.dbml` file.

```bash
ERD_DB=manufacturing_erp_eval node scripts/generate-dbml-erd.js > erd.json
python -c "import json,pathlib; [pathlib.Path(p).write_text(c, encoding='utf-8', newline='\n') for p, c in json.load(open('erd.json', encoding='utf-8'))['files'].items()]"
```
