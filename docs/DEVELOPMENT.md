# Development Guide

## 1. Repository Layout

```text
SmartWareHouse/
├── docker-compose.yml
├── .env.example
├── docker/
│   └── init-dbs.sh
├── docs/
├── smartwarehouse-gateway/
├── smartwarehouse-order-service/
├── smartwarehouse-inventory/
├── smartwarehouse-production-planning/
└── smartwarehouse-frontend/
```

Each backend service contains its own source code, configuration, schema initialization, and Dockerfile. Backend modules use the Maven Wrapper (`./mvnw`). The frontend uses Vite and npm.

## 2. Service Ownership

- Gateway: browser-facing routing.
- Order Service: order lifecycle and delivery selection persistence.
- Inventory Service: stock, reservations, BOM, Kanban bins, warehouses, plots, and order storage.
- Production Planning Service: scheduling, plans, tasks, production lines, and production resources.

Keep cross-service data access behind service contracts. Do not read another service's database directly.

## 3. Local Development

Start PostgreSQL and backend services using Docker Compose, then run the frontend separately:

```bash
docker compose up --build -d
cd smartwarehouse-frontend
npm install
npm run dev
```

For service-specific execution outside Docker, use the service's Maven Wrapper and configure its database URL and gRPC targets for host access. See the root project's original setup instructions and `DEPLOYMENT.md`.

## 4. API and gRPC Exploration

Use Swagger UI for REST endpoints. Order and Inventory gRPC reflection are enabled in the development configuration. The PPS service is a gRPC client and does not expose a gRPC server.

## 5. Configuration and Secrets

- Use `.env.example` as the template.
- Keep `.env` out of version control.
- Do not commit real passwords, tokens, or private connection strings.
- Use Docker service DNS names and container ports for service-to-service communication inside Compose.

## 6. Contribution Guidance

Before submitting changes:

1. Build or test the affected backend module.
2. Run the frontend production build if frontend files changed.
3. Update relevant documentation when APIs, business rules, statuses, or service boundaries change.
4. Avoid documenting planned features as implemented features.
