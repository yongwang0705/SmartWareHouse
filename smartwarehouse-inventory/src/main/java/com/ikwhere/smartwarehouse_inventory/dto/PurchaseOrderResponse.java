package com.ikwhere.smartwarehouse_inventory.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record PurchaseOrderResponse(
        Long id,
        String poNumber,
        Long supplierId,
        String supplierCode,
        String supplierName,
        String status,
        LocalDate expectedDelivery,
        LocalDateTime createdAt,
        LocalDateTime receivedAt,
        int orderedUnits,
        int receivedUnits,
        List<PurchaseOrderLineResponse> lines
) {
}
