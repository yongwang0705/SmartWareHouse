package com.ikwhere.smartwarehouse_inventory.dto;

public record PurchaseOrderLineResponse(
        Long lineId,
        Long productId,
        String productName,
        Boolean isProduct,
        Integer quantity,
        Integer receivedQuantity
) {
}
