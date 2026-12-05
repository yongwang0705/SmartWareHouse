# Business Workflows

## 1. End-to-End Order Fulfilment

```mermaid
flowchart TD
    A[Create Customer Order] --> B[Confirm Order]
    B --> C{Finished Goods Available?}
    C -->|Yes| D[Reserve Finished Goods]
    C -->|No| E[Mark Pending Production]
    E --> F[Generate Production Plan]
    F --> G[Review and Confirm Plan]
    G --> H[Reserve BOM Materials]
    H --> I[Start and Complete Production Tasks]
    I --> J[Add Finished Goods to Inventory]
    D --> K[Complete Order]
    J --> K
    K --> L{Storage Required?}
    L -->|Yes| M[Allocate Order to Warehouse Plots]
    L -->|No - Emergent Order| N[Ship Directly]
    M --> O[Select Delivery Option]
    O --> P[Ship Order]
    N --> P
```

## 2. Order Lifecycle

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> CONFIRMED: confirm
    CREATED --> CANCELLED: cancel
    CONFIRMED --> COMPLETED: complete when ready
    CONFIRMED --> CANCELLED: cancel when permitted
    COMPLETED --> IN_WAREHOUSE: store
    COMPLETED --> SHIPPED: direct ship
    IN_WAREHOUSE --> SHIPPED: ship
    SHIPPED --> [*]
    CANCELLED --> [*]
```

### Order statuses

| Status | Meaning |
|---|---|
| `CREATED` | Order created; stock has not yet been checked. |
| `CONFIRMED` | Stock checked; finished goods reserved or production required. |
| `COMPLETED` | Order is ready for storage or direct shipping; inventory is not necessarily deducted yet. |
| `IN_WAREHOUSE` | Order quantities allocated to warehouse plots. |
| `SHIPPED` | Shipment recorded and stock fulfilled. |
| `CANCELLED` | Order cancelled; applicable reservations are released. |

### Production statuses

| Status | Meaning |
|---|---|
| `AWAITING_CONFIRMATION` | Initial state before stock confirmation. |
| `READY` | Finished goods were reserved for the order. |
| `PENDING_PRODUCTION` | Available stock was insufficient. |
| `PLANNED` | A confirmed production plan covers the order. |
| `IN_PRODUCTION` | At least one production task has started. |
| `PRODUCTION_COMPLETED` | Completed task quantities cover all ordered lines. |
| `FULFILLED` | Order completion has been recorded. |

## 3. Confirmation Decision

1. Only `CREATED` orders can be confirmed.
2. Inventory availability is checked for every ordered product.
3. If every line is fully available, the Order Service requests a reservation using reference `ORDER-{id}`.
4. If stock is insufficient, or a concurrent reservation wins the stock, the order becomes `PENDING_PRODUCTION`.
5. A successful remote reservation is released if the surrounding order transaction rolls back.

## 4. Production-Required Order

1. Confirm an order whose quantity exceeds available finished goods.
2. Generate a production plan for a date window containing the order due date.
3. Review the draft plan and resolve material or capacity shortages.
4. Confirm the plan. BOM materials are reserved under a plan reference.
5. Start and complete production tasks.
6. Completed tasks add finished goods to inventory.
7. When completed quantities cover the order, production status becomes `PRODUCTION_COMPLETED`.
8. Complete the order, allocate it to plots if warehouse storage is required, then ship it.

## 5. Stock-Covered Order

1. Create and confirm an order with sufficient finished-goods inventory.
2. The order becomes `READY` and the finished goods are reserved.
3. Complete the order.
4. Either allocate it to warehouse plots and ship, or ship directly if it is an emergent order.
5. Shipping fulfils the stock reservation and records the selected delivery details.

## 6. JIT Replenishment Workflow

Kanban is an independent operational view, not a step in the standard order lifecycle.

1. Inspect JIT-enabled bins and identify a `LOW`, `REORDER`, or `CRITICAL` condition.
2. Create a replenishment plan with a target quantity up to bin capacity.
3. Confirm the plan and reserve the required BOM materials.
4. Execute the production tasks.
5. Production completion adds finished goods to inventory.
6. Refreshing inventory/Kanban data reflects the updated bin condition.

## 7. Direct Shipping for Emergent Orders

An order in `COMPLETED` can be shipped directly without first being allocated to warehouse plots. This path is intended for emergent orders. Orders stored in a warehouse use the `IN_WAREHOUSE` shipping path.
