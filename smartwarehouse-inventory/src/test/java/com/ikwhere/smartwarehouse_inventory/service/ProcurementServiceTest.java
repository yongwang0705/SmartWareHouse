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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProcurementServiceTest {

    @Mock
    private ProcurementRepository procurementRepository;

    @Mock
    private InventoryRepository inventoryRepository;

    @InjectMocks
    private ProcurementService procurementService;

    @Test
    void createPurchaseOrderAddsEveryMaterialLine() {
        when(procurementRepository.findSupplierById(1L))
                .thenReturn(Optional.of(supplier()));
        when(inventoryRepository.findByProductId(201L))
                .thenReturn(Optional.of(material(201L, "Keycap Set")));
        when(inventoryRepository.findByProductId(203L))
                .thenReturn(Optional.of(material(203L, "Keyboard PCB")));
        when(procurementRepository.insertPurchaseOrder(
                eq(1L), any(LocalDate.class)))
                .thenReturn(10L);

        PurchaseOrderResponse expected = purchaseOrder("ORDERED");
        when(procurementRepository.findPurchaseOrderById(10L))
                .thenReturn(Optional.of(expected));

        PurchaseOrderResponse result =
                procurementService.createPurchaseOrder(request());

        assertThat(result).isSameAs(expected);
        verify(procurementRepository).updatePurchaseOrderNumber(
                eq(10L), anyString());
        verify(procurementRepository).insertPurchaseOrderLine(10L, 201L, 25);
        verify(procurementRepository).insertPurchaseOrderLine(10L, 203L, 10);
    }

    @Test
    void createPurchaseOrderRejectsFinishedProducts() {
        when(procurementRepository.findSupplierById(1L))
                .thenReturn(Optional.of(supplier()));
        when(inventoryRepository.findByProductId(201L))
                .thenReturn(Optional.of(new Inventory(
                        1L,
                        201L,
                        "Laptop",
                        10,
                        0,
                        LocalDateTime.now(),
                        true
                )));

        assertThatThrownBy(() -> procurementService.createPurchaseOrder(
                request()
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("only contain raw materials");

        verify(procurementRepository, never()).insertPurchaseOrder(
                anyLong(), any(LocalDate.class));
    }

    @Test
    void receivePurchaseOrderAddsStockForEveryLineOnce() {
        ProcurementRepository.PurchaseOrderHeader order = header("ORDERED");
        when(procurementRepository.lockPurchaseOrder(10L))
                .thenReturn(Optional.of(order));
        when(procurementRepository.findLinesByPurchaseOrder(10L))
                .thenReturn(lines());
        when(inventoryRepository.addStock(201L, 25)).thenReturn(true);
        when(inventoryRepository.addStock(203L, 10)).thenReturn(true);

        PurchaseOrderResponse received = purchaseOrder("RECEIVED");
        when(procurementRepository.findPurchaseOrderById(10L))
                .thenReturn(Optional.of(received));

        PurchaseOrderResponse result =
                procurementService.receivePurchaseOrder(10L);

        assertThat(result).isSameAs(received);
        verify(inventoryRepository).addStock(201L, 25);
        verify(inventoryRepository).addStock(203L, 10);
        verify(procurementRepository).markLinesReceived(10L);
        verify(procurementRepository).markPurchaseOrderReceived(10L);
    }

    @Test
    void receivePurchaseOrderRejectsAnAlreadyReceivedOrder() {
        when(procurementRepository.lockPurchaseOrder(10L))
                .thenReturn(Optional.of(header("RECEIVED")));

        assertThatThrownBy(() ->
                procurementService.receivePurchaseOrder(10L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Only ordered purchase orders");

        verify(inventoryRepository, never()).addStock(
                anyLong(), eq(25));
    }

    @Test
    void receivePurchaseOrderFailsWhenStockCannotBeAdded() {
        when(procurementRepository.lockPurchaseOrder(10L))
                .thenReturn(Optional.of(header("ORDERED")));
        when(procurementRepository.findLinesByPurchaseOrder(10L))
                .thenReturn(lines());
        when(inventoryRepository.addStock(201L, 25)).thenReturn(false);

        assertThatThrownBy(() ->
                procurementService.receivePurchaseOrder(10L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Could not add stock");

        verify(procurementRepository, never()).markPurchaseOrderReceived(
                10L);
    }

    @Test
    void createSupplierRejectsDuplicateCodes() {
        when(procurementRepository.supplierCodeExists("SUP-ACME"))
                .thenReturn(true);

        assertThatThrownBy(() -> procurementService.createSupplier(
                new CreateSupplierRequest(
                        "sup-acme",
                        "Acme Components",
                        null,
                        null,
                        null,
                        7
                )
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already exists");

        verify(procurementRepository, never()).insertSupplier(
                anyString(),
                anyString(),
                any(),
                any(),
                any(),
                any()
        );
    }

    private static CreatePurchaseOrderRequest request() {
        return new CreatePurchaseOrderRequest(
                1L,
                LocalDate.now().plusDays(7),
                List.of(
                        new PurchaseOrderLineRequest(201L, 25),
                        new PurchaseOrderLineRequest(203L, 10)
                )
        );
    }

    private static Supplier supplier() {
        return new Supplier(
                1L,
                "SUP-ACME",
                "Acme Components",
                "Jordan Lee",
                "orders@acme.example",
                "+1 416 555 0100",
                7,
                "ACTIVE",
                LocalDateTime.now()
        );
    }

    private static Inventory material(Long productId, String name) {
        return new Inventory(
                1L,
                productId,
                name,
                100,
                0,
                LocalDateTime.now(),
                false
        );
    }

    private static ProcurementRepository.PurchaseOrderHeader header(
            String status) {

        return new ProcurementRepository.PurchaseOrderHeader(
                10L,
                "PO-2026-0010",
                1L,
                "SUP-ACME",
                "Acme Components",
                status,
                LocalDate.now().plusDays(7),
                LocalDateTime.now(),
                null
        );
    }

    private static List<PurchaseOrderLineResponse> lines() {
        return List.of(
                new PurchaseOrderLineResponse(
                        1L,
                        201L,
                        "Keycap Set",
                        false,
                        25,
                        0
                ),
                new PurchaseOrderLineResponse(
                        2L,
                        203L,
                        "Keyboard PCB",
                        false,
                        10,
                        0
                )
        );
    }

    private static PurchaseOrderResponse purchaseOrder(String status) {
        return new PurchaseOrderResponse(
                10L,
                "PO-2026-0010",
                1L,
                "SUP-ACME",
                "Acme Components",
                status,
                LocalDate.now().plusDays(7),
                LocalDateTime.now(),
                null,
                35,
                0,
                lines()
        );
    }
}
