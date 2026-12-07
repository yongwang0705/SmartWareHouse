package com.ikwhere.smartwarehouse_inventory.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSupplierRequest(
        @NotBlank @Size(max = 50) String code,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 150) String contactName,
        @Email @Size(max = 255) String email,
        @Size(max = 50) String phone,
        @Min(0) @Max(365) Integer leadTimeDays
) {
}
