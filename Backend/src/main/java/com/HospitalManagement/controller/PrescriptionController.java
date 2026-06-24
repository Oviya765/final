package com.HospitalManagement.controller;

import com.HospitalManagement.entity.User;
import com.HospitalManagement.enums.Roles;
import com.HospitalManagement.requestdto.PrescriptionRequestDto;
import com.HospitalManagement.responsedto.PatientResponseDto;
import com.HospitalManagement.responsedto.PrescriptionResponseDto;
import com.HospitalManagement.service.AuthService;
import com.HospitalManagement.service.PatientService;
import com.HospitalManagement.service.PrescriptionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/prescriptions")
public class PrescriptionController {

    private final PrescriptionService prescriptionService;
    private final AuthService authService;
    private final PatientService patientService;

    public PrescriptionController(PrescriptionService prescriptionService,
                                  AuthService authService,
                                  PatientService patientService) {
        this.prescriptionService = prescriptionService;
        this.authService = authService;
        this.patientService = patientService;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('CLINICIAN','PHARMACIST')")
    public List<PrescriptionResponseDto> getAllPrescriptions() {
        return prescriptionService.getAllPrescriptions();
    }

    @GetMapping("/{rxId}")
    @PreAuthorize("hasAnyAuthority('CLINICIAN','PATIENT','PHARMACIST')")
    public PrescriptionResponseDto getPrescriptionById(@PathVariable Long rxId) {
        PrescriptionResponseDto prescription = prescriptionService.getPrescriptionById(rxId);
        User currentUser = authService.getAuthenticatedUser();
        if (currentUser.getRole() == Roles.PATIENT) {
            PatientResponseDto patient = patientService.getPatientByEmail(currentUser.getEmail());
            if (patient == null || !prescription.patientId().equals(patient.patientId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Access Denied: You are not authorized to view this prescription.");
            }
        }
        return prescription;
    }

    @GetMapping("/patient/{patientId}")
    @PreAuthorize("hasAnyAuthority('CLINICIAN','PATIENT','PHARMACIST','ADMIN')")
    public List<PrescriptionResponseDto> getPrescriptionsByPatient(@PathVariable Long patientId) {
        User currentUser = authService.getAuthenticatedUser();
        if (currentUser.getRole() == Roles.PATIENT) {
            PatientResponseDto patient = patientService.getPatientByEmail(currentUser.getEmail());
            if (patient == null || !patientId.equals(patient.patientId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Access Denied: You are not authorized to view other patient's prescriptions.");
            }
        }
        return prescriptionService.getPrescriptionsByPatientId(patientId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CLINICIAN')")
    public PrescriptionResponseDto createPrescription(@Valid @RequestBody PrescriptionRequestDto requestDto) {
        return prescriptionService.createPrescription(requestDto);
    }

    @PutMapping("/{rxId}")
    @PreAuthorize("hasAuthority('CLINICIAN')")
    public PrescriptionResponseDto updatePrescription(
            @PathVariable("rxId") Long rxId,
            @Valid @RequestBody PrescriptionRequestDto requestDto
    ) {

        System.out.println("PATCH rxId = " + rxId);
        System.out.println("PATCH requestDto = " + requestDto);
        return prescriptionService.updatePrescription(rxId, requestDto);
    }

    @PatchMapping("/status/{rxId}")
    @PreAuthorize("hasAuthority('CLINICIAN')")
    public PrescriptionResponseDto updatePrescriptionStatus(
            @PathVariable Long rxId,
            @RequestBody PrescriptionRequestDto requestDto
    ) {
        return prescriptionService.updatePrescription(rxId, requestDto);
    }

    @DeleteMapping("/{rxId}")
    @PreAuthorize("hasAuthority('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePrescription(@PathVariable Long rxId) {
        prescriptionService.deletePrescription(rxId);
    }
}