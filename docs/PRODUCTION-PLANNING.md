# Production Planning and Execution

## 1. Overview

The Production Planning Service (PPS) generates deterministic, line-based schedules from confirmed orders awaiting production. It uses order due dates and priorities, finished-goods availability, BOM requirements, production-line throughput, working calendars, and existing line bookings.

PPS owns `production_db` and obtains Order and Inventory data through gRPC rather than reading their databases.

## 2. Scheduling Behaviour

The active `LineSchedulingEngine` follows these rules:

1. **Order ordering:** earliest due date first, then priority (`HIGH`, `NORMAL`, `LOW`), creation time, and order ID.
2. **Finished-goods allocation:** available finished goods are allocated in that order. Production quantity is `ordered quantity - allocated quantity`, never negative.
3. **BOM check:** each task requires production quantity multiplied by component quantity per unit. Available materials are tracked across the batch to avoid promising the same stock twice.
4. **Line selection:** required minutes are calculated as `ceil(quantity × 60 / unitsPerHour)`. The engine simulates line availability against working-calendar days and existing bookings, then chooses the line that finishes earliest. Lowest line ID breaks ties.
5. **Risk and capacity:** a task ending after its order due date is `AT_RISK`; a task that cannot fit on any line is `CAPACITY_SHORTAGE`.
6. **Persistence:** tasks, line assignments, and material requirements are stored in a `DRAFT` plan.

The request's `algorithm` field is stored as metadata. The implemented plan-generation strategy is earliest-due-date-then-priority; no alternative algorithm is currently implemented.

## 3. Plan Lifecycle

| Status | Meaning |
|---|---|
| `DRAFT` | Editable generated plan. |
| `VALIDATING` | Transient claim during confirmation. |
| `CONFIRMED` | Materials reserved; covered orders marked `PLANNED`. |
| `IN_PROGRESS` | At least one task has started. |
| `COMPLETED` | All tasks completed. |
| `CANCELLED` | Plan cancelled; confirmed-plan reservations are released. |

## 4. Task Statuses

| Status | Meaning |
|---|---|
| `SCHEDULED` | Scheduled within the due date. |
| `AT_RISK` | Estimated completion is after the due date. |
| `MATERIAL_SHORTAGE` | BOM materials are insufficient; blocks confirmation. |
| `CAPACITY_SHORTAGE` | No line can fit the task; blocks confirmation. |
| `IN_PROGRESS` | Task started. |
| `COMPLETED` | Task finished; finished goods added to inventory. |
| `CANCELLED` | Task cancelled with its plan. |

## 5. Plan Confirmation and Material Reservation

- Confirmation revalidates and reserves aggregate BOM requirements.
- If any task has `MATERIAL_SHORTAGE` or `CAPACITY_SHORTAGE`, confirmation returns `409` and the plan remains a draft.
- Materials are reserved under a plan reference such as `PLAN-YYYY-NNNN`.
- If the remote reservation succeeds but the local commit fails, PPS issues a compensating release.
- Cancelling a confirmed plan releases its reservation before marking the plan cancelled.

## 6. Production Execution

1. Start a scheduled task.
2. The plan and associated order production status move into progress.
3. Complete the task.
4. Finished goods are added to Inventory.
5. When the final task completes, the plan's reserved BOM materials are consumed.
6. When completed task quantities cover all ordered lines, the order's production status becomes `PRODUCTION_COMPLETED`.

## 7. Manual Plan Editing

While a plan is `DRAFT` (or the legacy `VALIDATED` state), users can add, edit, or remove scheduled task parts. Editing rebuilds BOM requirements and replaces line assignment. A null line leaves the part unassigned.

## 8. JIT Replenishment Plans

A replenishment plan can be generated for a product with a target quantity, subject to the bin capacity and current available stock. The request is rejected if the product already has at least the requested target quantity available.

## 9. Important Implementation Note

The retained operation/work-centre/employee-level scheduling engine has unit-test coverage, but the current production-plan workflow uses the line-based scheduling engine.
