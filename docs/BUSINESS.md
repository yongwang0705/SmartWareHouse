# Business Overview

## 1. Purpose

SmartWareHouse demonstrates an integrated manufacturing and supply chain process. It coordinates customer demand, finished-goods availability, production, materials, warehouse storage, and outbound delivery.

The system is broader than a warehouse-only application: it includes order fulfilment and production planning as well as warehouse operations.

## 2. Business Capabilities

### Order Management
Users can create, confirm, complete, store, ship, and cancel customer orders. Order status represents the commercial/fulfilment lifecycle, while production status separately represents stock or production readiness.

### Stock Reservation
When an order is confirmed, each ordered product is checked against available finished goods. If every line can be covered, stock is reserved. If any line is short, the order is marked as pending production and no partial finished-goods reservation is made by the confirmation flow.

### Production Planning and Execution
Pending production orders are scheduled against production lines using due date, priority, BOM requirements, working calendar, existing bookings, and line throughput. Confirming a plan reserves the aggregate BOM materials. Task completion adds finished goods to inventory; reserved BOM materials are consumed when the final task completes.

### Inventory and JIT Kanban
Inventory tracks on-hand and reserved quantities. JIT Kanban provides a view of bin conditions and supports replenishment-plan creation for low, reorder, or critical bins.

Kanban is a monitoring and replenishment capability across business functions. It is not a stage between production and warehousing.

### Warehouse Management
The Inventory Service manages physical warehouse sites and storage plots. A plot has a type, area, product assignment, and unit capacity. Stock can be allocated to plots and moved between compatible plots.

### Delivery and Shipping
Completed orders can be stored in warehouse plots before shipping. Emergent orders can be shipped directly from the completed state. Delivery options are compared by mode, cost, transit time, container/LCL sizing, and deadline feasibility.

## 3. Core Business Concepts

| Concept | Meaning |
|---|---|
| Order status | Commercial and fulfilment lifecycle state. |
| Production status | Stock readiness or production progress for an order. |
| Finished goods | Products ready to fulfil customer demand. |
| BOM | Bill of Materials: component quantities required to manufacture a product. |
| Material reservation | Stock reserved for an order or production plan. |
| Production plan | A schedule containing production tasks and line assignments. |
| Production task | A scheduled quantity of a product on a production line. |
| Kanban bin | A JIT-enabled inventory location with a trigger level and capacity. |
| Warehouse plot | A physical storage area within a warehouse. |

## 4. Order and Production Status Are Separate

An order can be commercially `CONFIRMED` while its production status is `PENDING_PRODUCTION`, `PLANNED`, or `IN_PRODUCTION`. This separation is important: confirmation does not necessarily mean that the finished goods are already available.

See [Business Workflows](WORKFLOWS.md) for the lifecycle and decision paths.
