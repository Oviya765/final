package com.HospitalManagement.requestdto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;

public record InvoiceRequestDto(
        @NotNull Long patientId,
        Long encounterId,
        String lineItemsJson,
        @DecimalMin(value = "0.0", inclusive = true) Double subtotal,
        @DecimalMin(value = "0.0", inclusive = true) Double taxes,
        @DecimalMin(value = "0.0", inclusive = true) Double totalAmount,
        LocalDateTime issuedAt,
        LocalDateTime dueDate,
        @NotBlank String status,
        List<InvoiceServiceItemRequestDto> serviceItems
)
{
    public InvoiceRequestDto(
            Long patientId,
            Long encounterId,
            String lineItemsJson,
            Double subtotal,
            Double taxes,
            Double totalAmount,
            LocalDateTime issuedAt,
            LocalDateTime dueDate,
            String status
    ) {
        this(patientId, encounterId, lineItemsJson, subtotal, taxes, totalAmount, issuedAt, dueDate, status, null);
    }
}