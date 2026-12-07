# Inventory, Kanban and Warehousing

## 1. Inventory Model

Available stock is calculated as:

```text
availableQuantity = quantity - reservedQuantity
```

Stock reservations use conditional SQL updates so that concurrent requests cannot reserve more than the available quantity.

Reservations are recorded with a reference, such as `ORDER-{id}` or `PLAN-YYYY-NNNN`. Repeating the same reservation reference is idempotent.

## 2. Kanban: Operational Visibility, Not a Workflow Stage

Kanban is an independent monitoring and replenishment capability. It does not sit between production execution and warehouse storage in the standard order workflow.

The operational view should help users understand three connected areas:

- **Production progress:** the progress of production plans and tasks.
- **Order completion:** which orders are pending, in production, production-completed, or fulfilled.
- **Inventory condition:** whether JIT-enabled bins are healthy, low, due for reorder, critical, or overstocked.

The Kanban API returns JIT-enabled inventory rows joined with optional bin configuration. Bin status is derived from available quantity, trigger level, and capacity.

## 3. Bin Status Rules

| Status | Condition |
|---|---|
| `CRITICAL` | `availableQuantity <= 0` |
| `REORDER` | `availableQuantity <= triggerLevel` |
| `OVERSTOCK` | `availableQuantity > capacity` |
| `LOW` | `availableQuantity * 2 <= capacity` |
| `HEALTHY` | None of the above conditions apply |

The response also includes fill percentage, stock age, bin deployment age, and days since the last trigger.

## 4. JIT Replenishment

From a `LOW`, `REORDER`, or `CRITICAL` bin, the frontend can request a replenishment plan. The target quantity can be set up to the bin capacity. The replenishment plan then follows the normal production-plan confirmation and execution process.

Typical sequence:

1. Monitor a bin.
2. Identify a replenishment condition.
3. Create a replenishment plan.
4. Confirm the plan and reserve BOM materials.
5. Execute production tasks.
6. Receive completed goods into inventory.
7. Refresh Kanban data to see the updated bin condition.

## 5. Warehouses and Storage Plots

Inventory owns physical warehouse storage.

| Entity | Responsibility |
|---|---|
| `warehouse` | Physical site, code, name, address, surface area, and status. |
| `warehouse_plot` | Storage plot code, name, type, area, occupied area, product assignment, unit capacity, and occupied units. |
| `warehouse_order_storage` | Records which plots hold quantities for a specific order. |

Supported plot types include `RACK`, `BIN`, `FLOOR`, `BULK`, and `COLD`.

Plot status is derived from occupancy: `EMPTY`, `OCCUPIED`, or `FULL`. Moves update source and destination occupancy and any order-storage allocations. A destination must be empty or assigned to the same product and must have enough remaining capacity.

## 6. Order Storage and Shipping

Completed orders can be allocated to warehouse plots. Allocations must cover every ordered line exactly. When a stored order ships, Inventory consumes the reservation if present, deducts stock, and releases the order's plot allocations.

Emergent orders can ship directly from `COMPLETED` without first being stored in plots.
