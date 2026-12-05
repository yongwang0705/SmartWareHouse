# SmartWareHouse

<p align="center">
  <img src="docs/images/smartwarehouse-banner.png" alt="SmartWareHouse" width="100%">
</p>

<p align="center">
  A Manufacturing and Supply Chain Management System built with Spring Boot microservices and React.
</p>

<p align="center">
  <img alt="Java 17" src="https://img.shields.io/badge/Java-17-orange">
  <img alt="Spring Boot" src="https://img.shields.io/badge/Spring%20Boot-4.x-brightgreen">
  <img alt="Spring Cloud Gateway" src="https://img.shields.io/badge/API%20Gateway-Spring%20Cloud-6DB33F">
  <img alt="PostgreSQL" src="https://img.shields.io/badge/PostgreSQL-17-4169E1">
  <img alt="gRPC" src="https://img.shields.io/badge/Communication-gRPC-2CA6A4">
  <img alt="React" src="https://img.shields.io/badge/Frontend-React%2018%20%2B%20Vite-61DAFB">
  <img alt="Docker Compose" src="https://img.shields.io/badge/Deployment-Docker%20Compose-2496ED">
</p>

---

## 1. Project Overview

SmartWareHouse is a containerized manufacturing and supply chain management platform. It connects customer order management, inventory control, production planning and execution, warehouse operations, and delivery management in one application.

The platform demonstrates how independently deployable services coordinate an end-to-end order fulfilment process, while an integrated React operations console provides visibility into day-to-day operations.

### What the system supports

- Manage customer orders from creation and confirmation through completion, storage, shipping, or cancellation.
- Check finished-goods availability and reserve stock when an order is confirmed.
- Queue orders for production when available stock cannot cover demand.
- Generate deterministic, production-line-based schedules using pending orders, BOMs, working calendars, and line throughput.
- Reserve BOM materials when a production plan is confirmed.
- Execute production tasks and update finished-goods and material inventory.
- Manage warehouses, storage plots, capacity, product assignments, and stock movements.
- Compare sea, air, and truck delivery options using cost, transit time, load sizing, and deadline feasibility.
- Monitor production progress, order status, and inventory conditions through the Kanban/operations views.

## 2. Business Capabilities

| Capability | What it does |
|---|---|
| Order Management | Create, confirm, complete, store, ship, and cancel customer orders. |
| Stock Reservation | Reserve finished goods when available; otherwise mark the order as requiring production. |
| Production Planning | Schedule pending demand across production lines and reserve required BOM materials on plan confirmation. |
| Production Execution | Start and complete tasks, receive finished goods into inventory, and consume reserved BOM materials. |
| Inventory Management | Track on-hand and reserved quantities, material availability, and stock movements. |
| JIT Kanban | Monitor production progress, order completion, and inventory conditions; create replenishment plans for eligible bins. |
| Warehouse Management | Manage physical warehouse sites, plots, area, unit capacity, product assignments, and plot-to-plot moves. |
| Order Storage & Shipping | Allocate completed orders to warehouse plots or ship emergent orders directly from production completion. |
| Delivery Selection | Compare sea, air, and truck options by quote, transit time, container/LCL sizing, and deadline feasibility. |

See [Business Overview](docs/BUSINESS.md) and [Business Workflows](docs/WORKFLOWS.md) for details.

## 3. How the Business Workflow Works

The standard order-fulfilment path is:

```text
Customer Order
      |
      v
Stock Availability Check
      |
      +------------------------------+
      |                              |
      v                              v
Finished Goods Available       Production Required
      |                              |
      |                        Production Planning
      |                              |
      |                        Production Execution
      |                              |
      |                        Finished Goods Added
      |                              |
      +---------------+--------------+
                      |
                      v
                Order Completion
                      |
             +--------+--------+
             |                 |
             v                 v
       Warehouse Storage   Direct Shipping
             |            (Emergent Order)
             +--------+--------+
                      |
                      v
              Delivery Selection
                      |
                      v
                   Shipping
                      |
                      v
                Customer Delivery
```

**Kanban is not a step in this workflow.** It is a cross-functional monitoring and replenishment capability that provides visibility across production progress, order completion, and inventory status. See [Kanban and Inventory](docs/INVENTORY-AND-KANBAN.md).

## 4. Kanban and Operational Visibility

The Kanban view is an operational monitoring capability, not a sequential stage in order fulfilment.

It brings together three perspectives:

- **Production progress:** plans, tasks, and completion progress.
- **Order status:** pending production, in-production, production-completed, and fulfilled states.
- **Inventory status:** healthy, low, reorder, critical, and overstock conditions.

JIT-enabled bins can also be monitored against trigger levels and capacity. Eligible low, reorder, or critical bins can be used to create a replenishment plan, with a target quantity up to the bin capacity.

## 5. System Architecture

The browser communicates with the backend through the API Gateway. Backend services own their business data and coordinate through typed gRPC calls.

```mermaid
flowchart TB
    UI[React + TypeScript Operations Console]
    GW[Spring Cloud API Gateway]
    ORD[Order Service]
    INV[Inventory Service]
    PPS[Production Planning Service]
    DB[(PostgreSQL 17<br/>order_db · inventory_db · production_db)]

    UI -->|HTTP| GW
    GW --> ORD
    GW --> INV
    GW --> PPS
    ORD -->|gRPC| INV
    PPS -->|gRPC| ORD
    PPS -->|gRPC| INV
    ORD --> DB
    INV --> DB
    PPS --> DB
```

| Component | Responsibility |
|---|---|
| React Frontend | Operations console; communicates with the API Gateway. |
| API Gateway | Single browser-facing HTTP entry point and path-based routing. |
| Order Service | Order lifecycle, order items, and delivery selections. |
| Inventory Service | Stock, reservations, BOM data, Kanban bins, warehouses, plots, and order storage allocations. |
| Production Planning Service | Plans, tasks, production lines, scheduling, routes, work centres, employees, and working calendar. |
| PostgreSQL | One server hosting three logical databases owned by the services. |

For service communication, design decisions, and database boundaries, see [System Architecture](docs/SYSTEM-ARCHITECTURE.md).

## 6. Technology Stack

| Layer | Technologies |
|---|---|
| Backend | Java 17, Spring Boot 4.x |
| API Gateway | Spring Cloud Gateway (WebFlux) |
| Service communication | REST, gRPC, Protocol Buffers |
| Persistence | PostgreSQL 17, Spring JDBC / `JdbcTemplate` |
| API documentation | Springdoc OpenAPI, Swagger UI |
| Frontend | React 18, TypeScript 5.7, Vite 6 |
| UI styling | Tailwind CSS 3.4 |
| Build | Maven Wrapper, npm |
| Local deployment | Docker, Docker Compose |

## 7. Getting Started

### Prerequisites

- Docker Engine or Docker Desktop with the Compose plugin
- Git
- Node.js 20+ and npm (frontend only)

Java and PostgreSQL do not need to be installed locally when running the backend with Docker Compose.

### Start the backend

```bash
git clone https://github.com/yongwang0705/SmartWareHouse.git
cd SmartWareHouse
cp .env.example .env
# Edit .env if required; do not commit real credentials.
docker compose up --build -d
docker compose ps
```

### Start the frontend

```bash
cd smartwarehouse-frontend
cp .env.example .env
npm install
npm run dev
```

Open the frontend at <http://localhost:5173>. The API Gateway is available at <http://localhost:8080>.

### Useful links

- Aggregated Swagger UI: <http://localhost:8080/swagger-ui.html>
- Order Service Swagger UI: <http://localhost:8081/swagger-ui.html>
- Inventory Service Swagger UI: <http://localhost:8082/swagger-ui.html>
- Production Planning Swagger UI: <http://localhost:8083/swagger-ui.html>

For environment variables, ports, Docker commands, and troubleshooting, see [Deployment Guide](docs/DEPLOYMENT.md).

## 8. Documentation

### Business documentation
- [Business Overview](docs/BUSINESS.md)
- [Business Workflows](docs/WORKFLOWS.md)
- [Production Planning](docs/PRODUCTION-PLANNING.md)
- [Inventory, Kanban and Warehousing](docs/INVENTORY-AND-KANBAN.md)

### Technical documentation
- [System Architecture](docs/SYSTEM-ARCHITECTURE.md)
- [Database Design](docs/DATABASE-DESIGN.md)
- [API Reference](docs/API-REFERENCE.md)

### Developer documentation
- [Deployment Guide](docs/DEPLOYMENT.md)
- [Development Guide](docs/DEVELOPMENT.md)
- [Testing Guide](docs/TESTING.md)

## 9. Demo Scope and Current Limitations

This repository is a learning and demonstration project. The current implementation has the following limitations:

- Product information is provided by an in-memory mock catalog; there is no dedicated Product service.
- Delivery quotes use deterministic demonstration data. No carrier is contacted and no booking is made.
- The frontend runs separately through Vite and is not included in the current Docker Compose stack.
- The three logical databases share one PostgreSQL server.
- Authentication, authorization, and audit trail are not implemented; development CORS is permissive.
- Cross-service failure handling uses compensating actions rather than a full saga/outbox/event-driven implementation.
- The Suppliers page is a roadmap placeholder; seeded procurement tables do not have an API.
- The active production scheduling path is line-based. The retained operation/employee-level scheduling logic is not used for plan generation.

## 10. Roadmap

Potential next steps include authentication and gateway rate limiting, Testcontainers integration tests, CI pipelines, outbox/event-driven integration, real carrier APIs and tracking, observability, frontend containerization, and database migrations with Flyway or Liquibase.

## License

Add the license that applies to this repository before distributing the project.
