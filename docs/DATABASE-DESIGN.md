# Database Design

## 1. Overview

One PostgreSQL 17 server hosts three logical databases. Each backend service owns its database; services do not directly query other services' schemas. Cross-domain operations use gRPC.

## 2. `order_db`

| Table | Purpose |
|---|---|
| `orders` | Customer, order status, total, due date, priority, production status, and delivery fields. |
| `order_items` | Product, name, quantity, and unit price per order line. |

## 3. `inventory_db`

| Table | Purpose |
|---|---|
| `inventory` | On-hand and reserved quantities, product name, JIT/min-stock flags. |
| `material_reservation` | Reference-based reservation rows with `RESERVED`, `RELEASED`, or `FULFILLED` status. |
| `product_bom` | Parent/component quantities. |
| `kanban_bins` | Bin identity, capacity, trigger threshold, and last-trigger timestamp. |
| `warehouse` | Physical sites and surface area. |
| `warehouse_plot` | Plot layout, type, area, capacity, and product assignment. |
| `warehouse_order_storage` | Order-to-plot quantity allocations. |
| `production_work_orders` | Seeded demonstration procurement data; no API currently exposed. |
| `purchase_orders` | Seeded demonstration procurement data; no API currently exposed. |

## 4. `production_db`

| Area | Tables |
|---|---|
| Plans and tasks | `production_plan`, `production_task` |
| Lines and assignments | `production_line`, `production_line_assignment` |
| Material requirements | `product_bom`, `production_material_requirement` |
| Configuration | `production_routing`, `routing_operation`, `work_center`, `employee`, `employee_skill`, `employee_shift`, `employee_unavailability`, `production_working_calendar` |
| Retained legacy scheduling | `production_resource_assignment` |

## 5. Schema Initialization

The current project uses schema initialization with `CREATE TABLE IF NOT EXISTS` and `ALTER TABLE ... ADD COLUMN IF NOT EXISTS` to update development schemas during service startup. A production deployment should use a dedicated migration tool such as Flyway or Liquibase.
