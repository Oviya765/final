package com.HospitalManagement.responsedto;

public record ServiceItemResponseDto(
        Long serviceItemId,
        String code,
        String name,
        Double price,
        String department,
        String billingCategory,
        String status
) {
}
