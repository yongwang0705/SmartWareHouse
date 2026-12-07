package com.ikwhere.smartwarehouse_inventory.service;

import com.ikwhere.smartwarehouse_inventory.dto.CreatePurchaseOrderRequest;
import com.ikwhere.smartwarehouse_inventory.dto.CreateSupplierRequest;
import com.ikwhere.smartwarehouse_inventory.dto.PurchaseOrderLineRequest;
import com.ikwhere.smartwarehouse_inventory.dto.PurchaseOrderLineResponse;
import com.ikwhere.smartwarehouse_inventory.dto.PurchaseOrderResponse;
import com.ikwhere.smartwarehouse_inventory.model.Inventory;
import com.ikwhere.smartwarehouse_inventory.model.Supplier;
import com.ikwhere.smartwarehouse_inventory.repository.InventoryRepository;
import com.ikwhere.smartwarehouse_inventory.repository.ProcurementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class ProcurementService {

    private static final int DEFAULT_LEAD_TIME_DAYS = 7;

    private final ProcurementRepository procurementRepository;
    private final InventoryRepository inventoryRepository;

    public ProcurementService(
            ProcurementRepository procurementRepository,
            InventoryRepository inventoryRepository) {

        this.procurementRepository = procurementRepository;
        this.inventoryRepository = inventoryRepository;
    }

    @Transactional(readOnly = true)
    public List<Supplier> getSuppliers() {
        return procurementRepository.findAllSuppliers();
    }

    @Transactional
    public Supplier createSupplier(CreateSupplierRequest request) {
        String code = request.code().trim().toUpperCase();

        if (procurementRepository.supplierCodeExists(code)) {
            throw new IllegalStateException(
                    "A supplier with code " + code + " already exists"
            );
        }

        int leadTimeDays = request.leadTimeDays() == null
                ? DEFAULT_LEAD_TIME_DAYS
                : request.leadTimeDays();

        Long supplierId = procurementRepository.insertSupplier(
                code,
                request.name().trim(),
                trimToNull(request.contactName()),
                trimToNull(request.email()),
                trimToNull(request.phone()),
                leadTimeDays
        );

        return procurementRepository.findSupplierById(supplierId)
                .orElseThrow(() -> new IllegalStateException(
                        "Could not load the created supplier: " + supplierId
                ));
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrderResponse> getPurchaseOrders() {
        return procurementRepository.findAllPurchaseOrders();
    }

    @Transactional(readOnly = true)
    public PurchaseOrderResponse getPurchaseOrder(Long orderId) {
        return procurementRepository.findPurchaseOrderById(orderId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Purchase order not found: " + orderId
                ));
    }

    /**
     * Places a purchase order for raw materials. Finished products cannot be
     * purchased from suppliers and are rejected.
     */
    @Transactional
    public PurchaseOrderResponse createPurchaseOrder(
            CreatePurchaseOrderRequest request) {

        Supplier supplier = procurementRepository
                .findSupplierById(request.supplierId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Supplier not found: " + request.supplierId()
                ));

        if (!"ACTIVE".equalsIgnoreCase(supplier.status())) {
            throw new IllegalStateException(
                    "Supplier is not active: " + supplier.code()
            );
        }

        Map<Long, Integer> quantities = normalizeLines(request.lines());

        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            Inventory item = inventoryRepository
                    .findByProductId(entry.getKey())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Material not found: " + entry.getKey()
                    ));

            if (Boolean.TRUE.equals(item.isProduct())) {
                throw new IllegalStateException(
                        "Purchase orders can only contain raw materials; "
                                + item.productName()
                                + " is a finished product"
                );
            }
        }

        int leadTimeDays = supplier.leadTimeDays() == null
                ? DEFAULT_LEAD_TIME_DAYS
                : supplier.leadTimeDays();

        LocalDate expectedDelivery = request.expectedDelivery() == null
                ? LocalDate.now().plusDays(leadTimeDays)
                : request.expectedDelivery();

        if (expectedDelivery.isBefore(LocalDate.now())) {
            throw new IllegalStateException(
                    "Expected delivery cannot be in the past"
            );
        }

        Long orderId = procurementRepository.insertPurchaseOrder(
                supplier.id(),
                expectedDelivery
        );

        String purchaseOrderNumber = "PO-%d-%04d".formatted(
                LocalDate.now().getYear(),
                orderId
        );

        procurementRepository.updatePurchaseOrderNumber(
                orderId,
                purchaseOrderNumber
        );

        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            procurementRepository.insertPurchaseOrderLine(
                    orderId,
                    entry.getKey(),
                    entry.getValue()
            );
        }

        return getPurchaseOrder(orderId);
    }

    /**
     * Receives every outstanding line of a purchase order and adds each
     * material to inventory in one transaction.
     */
    @Transactional
    public PurchaseOrderResponse receivePurchaseOrder(Long orderId) {
        ProcurementRepository.PurchaseOrderHeader order =
                procurementRepository.lockPurchaseOrder(orderId)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Purchase order not found: " + orderId
                        ));

        if (!"ORDERED".equals(order.status())) {
            throw new IllegalStateException(
                    "Only ordered purchase orders can be received; "
                            + order.poNumber() + " is " + order.status()
            );
        }

        List<PurchaseOrderLineResponse> lines =
                procurementRepository.findLinesByPurchaseOrder(orderId);

        if (lines.isEmpty()) {
            throw new IllegalStateException(
                    "Purchase order " + order.poNumber()
                            + " has no line items"
            );
        }

        for (PurchaseOrderLineResponse line : lines) {
            int outstanding = line.quantity() - line.receivedQuantity();

            if (outstanding <= 0) {
                continue;
            }

            if (!inventoryRepository.addStock(
                    line.productId(),
                    outstanding
            )) {
                throw new IllegalStateException(
                        "Could not add stock for material: "
                                + line.productId()
                );
            }
        }

        procurementRepository.markLinesReceived(orderId);
        procurementRepository.markPurchaseOrderReceived(orderId);

        return getPurchaseOrder(orderId);
    }

    @Transactional
    public PurchaseOrderResponse cancelPurchaseOrder(Long orderId) {
        ProcurementRepository.PurchaseOrderHeader order =
                procurementRepository.lockPurchaseOrder(orderId)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Purchase order not found: " + orderId
                        ));

        if (!"ORDERED".equals(order.status())) {
            throw new IllegalStateException(
                    "Only ordered purchase orders can be cancelled; "
                            + order.poNumber() + " is " + order.status()
            );
        }

        procurementRepository.markPurchaseOrderCancelled(orderId);

        return getPurchaseOrder(orderId);
    }

    private Map<Long, Integer> normalizeLines(
            List<PurchaseOrderLineRequest> lines) {

        if (lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one raw material is required"
            );
        }

        Map<Long, Integer> quantities = new TreeMap<>();

        for (PurchaseOrderLineRequest line : lines) {
            if (line.productId() == null) {
                throw new IllegalArgumentException(
                        "Material product id is required"
                );
            }

            if (line.quantity() == null || line.quantity() <= 0) {
                throw new IllegalArgumentException(
                        "Quantity must be greater than zero"
                );
            }

            quantities.merge(
                    line.productId(),
                    line.quantity(),
                    Integer::sum
            );
        }

        return quantities;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
