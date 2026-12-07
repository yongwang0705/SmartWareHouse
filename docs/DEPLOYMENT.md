# Deployment and Local Setup

## 1. Prerequisites

- Docker Engine or Docker Desktop with the Compose plugin
- Git
- Node.js 20+ and npm for the frontend
- Optional: `grpcurl` and Postman

Java and PostgreSQL do not need to be installed locally when running the backend with Docker Compose.

## 2. Clone and Configure

```bash
git clone https://github.com/yongwang0705/SmartWareHouse.git
cd SmartWareHouse
cp .env.example .env
```

Edit `.env` if needed. Never commit real credentials.

Example variables:

```dotenv
POSTGRES_DB=order_db
POSTGRES_USER=scm_user
DB_PASSWORD=change_me

ORDER_DB_URL=jdbc:postgresql://postgres:5432/order_db
INVENTORY_DB_URL=jdbc:postgresql://postgres:5432/inventory_db
PRODUCTION_DB_URL=jdbc:postgresql://postgres:5432/production_db
```

## 3. Start Backend Services

```bash
docker compose up --build -d
docker compose ps
```

On first initialization, the PostgreSQL entrypoint creates the additional logical databases. Services initialize their schemas and seed data on startup.

If an existing PostgreSQL volume predates a newly added service/database, the database may need to be created manually. `docker compose down -v` resets the development volume but deletes local database data.

## 4. Start Frontend

```bash
cd smartwarehouse-frontend
cp .env.example .env
npm install
npm run dev
```

Open <http://localhost:5173>. The default API Gateway URL is <http://localhost:8080>.

## 5. Development Ports

| Component | Host address |
|---|---|
| Frontend | `http://localhost:5173` |
| API Gateway | `http://localhost:8080` |
| Order Service | `http://localhost:8081` |
| Inventory Service | `http://localhost:8082` |
| Inventory gRPC | `localhost:9090` |
| Production Planning | `http://localhost:8083` |
| PostgreSQL | `localhost:5435` |

Inside the Compose network, services use Docker DNS names and container ports, not host-mapped ports.

## 6. Useful Docker Commands

```bash
docker compose logs -f
docker compose logs -f order-service
docker compose up -d --build --no-deps order-service
docker compose stop
docker compose down
docker compose down -v  # Deletes the development database volume
```

## 7. Swagger UI

- Gateway aggregate: <http://localhost:8080/swagger-ui.html>
- Order: <http://localhost:8081/swagger-ui.html>
- Inventory: <http://localhost:8082/swagger-ui.html>
- Production: <http://localhost:8083/swagger-ui.html>

## 8. Security Notes

The current configuration is for local development. CORS is permissive, Swagger/OpenAPI is enabled, and authentication/authorization are not implemented. Do not expose this configuration as-is to an untrusted production network.
