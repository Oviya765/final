package com.HospitalManagement.requestdto;

public record MedicationRequestDto(
        String code,
        String name,
        String formulation,
        String strength,
        String atcCode,
        Boolean controlledFlag
) {
}
