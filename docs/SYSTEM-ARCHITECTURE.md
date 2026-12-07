# System Architecture

## 1. Overview

SmartWareHouse uses a React frontend, a Spring Cloud API Gateway, and three independently deployable Spring Boot business services. Each service owns a logical PostgreSQL database. Services do not query one another's schemas directly; cross-service operations use gRPC.

## 2. Logical Architecture

```mermaid
flowchart TB
    UI[React Frontend<br/>Vite · TypeScript]
    GW[API Gateway<br/>Spring Cloud Gateway :8080]
    ORD[Order Service<br/>REST :8081 · gRPC server :9090]
    INV[Inventory Service<br/>REST :8082 · gRPC server :9090]
    PPS[Production Planning<br/>REST :8083 · gRPC client]
    PG[(PostgreSQL 17<br/>order_db · inventory_db · production_db)]

    UI -->|HTTP /api/**| GW
    GW -->|/api/orders/**| ORD
    GW -->|/api/inventory/**| INV
    GW -->|/api/production/**| PPS

    ORD -->|gRPC: inventory lookup, reservation,<br/>storage and shipping| INV
    PPS -->|gRPC: pending orders and status| ORD
    PPS -->|gRPC: inventory, material reservation,<br/>finished goods| INV

    ORD --> PG
    INV --> PG
    PPS --> PG
```

## 3. Component Responsibilities

| Component | Responsibility |
|---|---|
| Frontend | React + TypeScript operations console. Talks only to the Gateway. |
| API Gateway | Browser-facing HTTP entry point; routes order, inventory, and production paths. |
| Order Service | Owns order lifecycle, order items, and delivery selections. Orchestrates stock checks, reservations, storage, and shipping through Inventory gRPC. |
| Inventory Service | Owns stock, reservations, BOMs, JIT Kanban bins, warehouses, plots, and order storage allocations. Exposes REST and gRPC. |
| Production Planning Service (PPS) | Owns plans, tasks, production lines, scheduling, routes, work centres, employees, and working calendar. Pulls pending orders from Order and reserves/fulfils materials through Inventory. |
| PostgreSQL | One server with three logical databases: `order_db`, `inventory_db`, and `production_db`. |
| Docker Compose | Runs PostgreSQL and the backend services. Frontend runs separately with Vite. |

## 4. REST and gRPC

- REST is used for browser-facing operations, interactive API documentation, and potential third-party integration.
- gRPC provides typed Protocol Buffers contracts for internal service-to-service calls.
- Order and Inventory expose gRPC servers. PPS acts as a gRPC client.
- The Order and Inventory gRPC servers enable reflection in the development configuration.

## 5. Data Ownership

| Database | Owning service | Main data |
|---|---|---|
| `order_db` | Order Service | Orders and order items |
| `inventory_db` | Inventory Service | Inventory, reservations, BOM, Kanban bins, warehouses, plots, storage allocations |
| `production_db` | Production Planning | Plans, tasks, lines, assignments, routing, work centres, employees, calendar |

## 6. Reliability and Concurrency

- Conditional stock updates prevent reservations from exceeding available stock.
- Deterministic lock ordering reduces deadlock risk in batch reservations.
- Reference-based reservations are idempotent.
- Plan confirmation claims a draft plan before remote material reservation to prevent concurrent confirmation.
- Compensating releases are used when a remote reservation succeeds but the local transaction fails.
- The system does not currently use a distributed transaction, saga framework, outbox, or event broker.

## 7. Known Architecture Limitations

- Three logical databases share one PostgreSQL server.
- Cross-service consistency relies on compensating actions.
- Authentication, authorization, and audit logging are not implemented.
- The current frontend is not part of Docker Compose.
- The active scheduler is line-based; retained operation/employee-level scheduling logic is not the active plan-generation path.
