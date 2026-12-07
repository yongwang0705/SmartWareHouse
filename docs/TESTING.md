# Testing Guide

## 1. Backend Tests

Run tests with the Maven Wrapper from each backend module:

```bash
cd smartwarehouse-gateway && ./mvnw test
cd ../smartwarehouse-order-service && ./mvnw test
cd ../smartwarehouse-inventory && ./mvnw test
cd ../smartwarehouse-production-planning && ./mvnw test
```

Docker image builds currently skip tests.

## 2. Production Scheduling Tests

`SchedulingEngineTest` covers scheduling concerns including:

- Priority and due-date ordering
- Finished-goods allocation
- Material and capacity shortages
- Skill matching
- Double booking
- Work-centre capacity
- Operation sequencing
- Due-date risk
- Deterministic results

Note: the active production-plan generation workflow uses the line-based scheduler. The retained operation-level engine is separately covered by tests.

## 3. Frontend Build

```bash
cd smartwarehouse-frontend
npm run build
```

## 4. Manual End-to-End Scenarios

### Stock covers an order
1. Create an order for a product with enough available stock.
2. Confirm and verify `READY`.
3. Complete the order.
4. Store it in plots or ship it directly if emergent.
5. Verify shipment and inventory effects.

### Production is required
1. Create and confirm an order whose quantity exceeds available stock.
2. Verify `PENDING_PRODUCTION`.
3. Generate and inspect a production plan.
4. Confirm the plan and verify material reservation.
5. Start and complete tasks.
6. Verify finished goods are added and order production status advances.
7. Complete, store if required, and ship the order.

### JIT replenishment
1. Find a `LOW`, `REORDER`, or `CRITICAL` bin.
2. Generate a replenishment plan up to bin capacity.
3. Confirm and execute the plan.
4. Refresh Kanban and verify inventory status.

## 5. Test Data Caution

Reservation and fulfilment operations modify stock. Use a disposable development database or restore seed data before repeating scenarios.
