package com.HospitalManagement.requestdto;

import com.HospitalManagement.enums.EncounterStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record EncounterRequestDto(

        @NotNull
        Long patientId,

        @NotBlank
        String visitType,

        @NotBlank
        String chiefComplaint,

        @NotBlank
        String vitalsJson,

        @NotBlank
        String notesJson,

        @NotBlank
        String diagnosesJson,

        @NotBlank
        String ordersJson,

        // Optional: the appointment this encounter is created from.
        // Null for walk-in / ad-hoc encounters with no booking.
        Long appointmentId,

        EncounterStatus status
) {
}