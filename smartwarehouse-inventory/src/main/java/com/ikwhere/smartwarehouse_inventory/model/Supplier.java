package com.ikwhere.smartwarehouse_inventory.model;

import java.time.LocalDateTime;

public record Supplier(
        Long id,
        String code,
        String name,
        String contactName,
        String email,
        String phone,
        Integer leadTimeDays,
        String status,
        LocalDateTime createdAt
) {
}
