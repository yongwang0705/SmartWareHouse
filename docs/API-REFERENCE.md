# API Reference

All REST endpoints are reachable through the API Gateway at `http://localhost:8080` and directly on the owning service's development port.

## 1. Orders — `/api/orders`

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/orders` | Create an order. |
| `GET` | `/api/orders` | List orders, newest first. |
| `GET` | `/api/orders/{id}` | Get order details. |
| `POST` | `/api/orders/{id}/confirm` | Check stock and reserve or queue production. |
| `POST` | `/api/orders/{id}/complete` | Complete when ready or production-completed. |
| `POST` | `/api/orders/{id}/store` | Allocate a completed order to warehouse plots. |
| `POST` | `/api/orders/{id}/ship` | Ship with selected delivery details. |
| `DELETE` | `/api/orders/{id}` | Cancel and release applicable reservations. |

## 2. Inventory — `/api/inventory`

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/inventory` | List inventory. |
| `GET` | `/api/inventory/{productId}` | Get one inventory row. |
| `POST` | `/api/inventory/{productId}/reserve?quantity=2` | Reserve available stock. |
| `POST` | `/api/inventory/{productId}/release?quantity=2` | Release reserved stock. |
| `GET` | `/api/inventory/bom` | List BOM relations. |
| `GET` | `/api/inventory/kanban` | Get JIT bins and derived status. |
| `GET` | `/api/inventory/warehouses` | Get warehouses, plots, and utilization. |
| `POST` | `/api/inventory/warehouses/{warehouseId}/plots` | Create a plot. |
| `PUT` | `/api/inventory/warehouses/{warehouseId}/plots/{plotId}` | Update a plot. |
| `DELETE` | `/api/inventory/warehouses/{warehouseId}/plots/{plotId}` | Delete a plot. |
| `POST` | `/api/inventory/warehouses/{warehouseId}/plots/{plotId}/move` | Move units to another plot. |

`AddStock` is currently available over gRPC and is used by PPS when a production task completes.

## 3. Production — `/api/production`

### Plans

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/production/plans/generate` | Generate a draft plan from pending orders. |
| `POST` | `/api/production/plans/replenish` | Generate a JIT replenishment plan. |
| `GET` | `/api/production/plans` | List plans and summary counts. |
| `GET` | `/api/production/plans/{id}` | Get plan, tasks, assignments, and materials. |
| `POST` | `/api/production/plans/{id}/confirm` | Reserve materials and mark orders planned. |
| `POST` | `/api/production/plans/{id}/cancel` | Cancel plan and release reservations. |

### Tasks

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/production/tasks?planId={id}` | List tasks; omit `planId` for all tasks. |
| `GET` | `/api/production/tasks/{id}` | Get task details. |
| `POST` | `/api/production/tasks/{id}/start` | Start a task. |
| `POST` | `/api/production/tasks/{id}/complete` | Complete a task and update inventory. |
| `POST` | `/api/production/plans/{planId}/tasks` | Add a manual task part. |
| `PUT` | `/api/production/plans/{planId}/tasks/{taskId}` | Edit a manual task part. |
| `DELETE` | `/api/production/plans/{planId}/tasks/{taskId}` | Remove a manual task part. |

### Configuration

| Method | Path | Description |
|---|---|---|
| `GET/POST` | `/api/production/lines` | List or create production lines. |
| `PUT` | `/api/production/lines/{id}` | Update a production line. |
| `GET/POST` | `/api/production/work-centers` | Work centres. |
| `GET/POST` | `/api/production/employees` | Employees. |
| `GET/POST` | `/api/production/employees/{id}/skills` | Employee skills. |
| `GET/POST` | `/api/production/employees/{id}/shifts` | Employee shifts. |
| `GET/POST` | `/api/production/employees/{id}/unavailability` | Employee leave/unavailability. |
| `GET/POST` | `/api/production/routings` | Routings. |
| `GET/POST` | `/api/production/routings/{id}/operations` | Routing operations. |
| `GET/POST` | `/api/production/working-calendar` | Working calendar. |
| `GET` | `/api/production/bom/{productId}` | Get BOM for a product. |
| `POST` | `/api/production/bom` | Create a BOM line. |

## 4. gRPC Contracts

### Inventory Service

| RPC | Purpose |
|---|---|
| `GetInventory` / `GetInventoryBatch` | Read product availability. |
| `ReserveStock` / `ReleaseStock` | Direct stock reservation operations. |
| `ReserveMaterials` / `ReleaseMaterials` / `FulfillMaterials` | Reference-based material operations. |
| `AddStock` | Receive finished goods from production. |
| `StoreOrderStorage` / `ShipStoredOrder` / `ReleaseOrderStorage` | Warehouse allocation and shipping. |

### Order Service

| RPC | Purpose |
|---|---|
| `GetPendingProductionOrders` | Retrieve orders awaiting planning in a date window. |
| `GetOrderRequirements` | Retrieve ordered quantities. |
| `UpdateProductionStatus` | Update production status from PPS. |

## 5. Swagger and OpenAPI

| Service | Swagger UI |
|---|---|
| Gateway aggregate | `http://localhost:8080/swagger-ui.html` |
| Order Service | `http://localhost:8081/swagger-ui.html` |
| Inventory Service | `http://localhost:8082/swagger-ui.html` |
| Production Planning | `http://localhost:8083/swagger-ui.html` |

OpenAPI JSON is available at `/v3/api-docs` on each service. Use the running Swagger UI as the source of truth if implementation changes.
