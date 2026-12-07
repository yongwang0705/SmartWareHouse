package com.ikwhere.smartwarehouse_inventory.controller;

import com.ikwhere.smartwarehouse_inventory.dto.CreatePurchaseOrderRequest;
import com.ikwhere.smartwarehouse_inventory.dto.CreateSupplierRequest;
import com.ikwhere.smartwarehouse_inventory.dto.PurchaseOrderResponse;
import com.ikwhere.smartwarehouse_inventory.model.Supplier;
import com.ikwhere.smartwarehouse_inventory.service.ProcurementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
public class ProcurementController {

    private final ProcurementService procurementService;

    public ProcurementController(ProcurementService procurementService) {
        this.procurementService = procurementService;
    }

    @GetMapping("/suppliers")
    public ResponseEntity<List<Supplier>> getSuppliers() {
        return ResponseEntity.ok(procurementService.getSuppliers());
    }

    @PostMapping("/suppliers")
    public ResponseEntity<Supplier> createSupplier(
            @Valid @RequestBody CreateSupplierRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(procurementService.createSupplier(request));
    }

    @GetMapping("/purchase-orders")
    public ResponseEntity<List<PurchaseOrderResponse>> getPurchaseOrders() {
        return ResponseEntity.ok(procurementService.getPurchaseOrders());
    }

    @GetMapping("/purchase-orders/{orderId}")
    public ResponseEntity<PurchaseOrderResponse> getPurchaseOrder(
            @PathVariable Long orderId) {

        return ResponseEntity.ok(
                procurementService.getPurchaseOrder(orderId)
        );
    }

    @PostMapping("/purchase-orders")
    public ResponseEntity<PurchaseOrderResponse> createPurchaseOrder(
            @Valid @RequestBody CreatePurchaseOrderRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(procurementService.createPurchaseOrder(request));
    }

    @PostMapping("/purchase-orders/{orderId}/receive")
    public ResponseEntity<PurchaseOrderResponse> receivePurchaseOrder(
            @PathVariable Long orderId) {

        return ResponseEntity.ok(
                procurementService.receivePurchaseOrder(orderId)
        );
    }

    @PostMapping("/purchase-orders/{orderId}/cancel")
    public ResponseEntity<PurchaseOrderResponse> cancelPurchaseOrder(
            @PathVariable Long orderId) {

        return ResponseEntity.ok(
                procurementService.cancelPurchaseOrder(orderId)
        );
    }
}
