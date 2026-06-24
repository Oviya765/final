package com.HospitalManagement.requestdto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record InvoiceServiceItemRequestDto(
        @NotBlank String serviceItemCode,
        @Min(1) Integer quantity
) {
}