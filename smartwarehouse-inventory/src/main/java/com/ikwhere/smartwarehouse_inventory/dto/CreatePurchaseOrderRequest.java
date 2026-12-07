package com.ikwhere.smartwarehouse_inventory.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

public record CreatePurchaseOrderRequest(
        @NotNull Long supplierId,
        LocalDate expectedDelivery,
        @NotEmpty @Valid List<PurchaseOrderLineRequest> lines
) {
}
