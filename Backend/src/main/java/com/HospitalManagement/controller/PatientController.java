package com.HospitalManagement.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.HospitalManagement.requestdto.PatientRequestDto;
import com.HospitalManagement.responsedto.PatientResponseDto;
import com.HospitalManagement.service.PatientService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/patients")
@RequiredArgsConstructor
public class PatientController {

    private final PatientService patientService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('RECEPTION', 'CLINICIAN', 'ADMIN', 'FINANCE_OFFICER')")
    public List<PatientResponseDto> getAllPatients() {
        return patientService.getAllPatients();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('RECEPTION', 'CLINICIAN', 'ADMIN', 'PATIENT', 'FINANCE_OFFICER')")
    public PatientResponseDto getPatientById(@PathVariable Long id) {
        return patientService.getPatientById(id);
    }

    @GetMapping("/mrn/{mrn}")
    @PreAuthorize("hasAnyAuthority('RECEPTION', 'CLINICIAN', 'ADMIN','LAB_TECHNICIAN')")
    public PatientResponseDto getPatientByMrn(@PathVariable String mrn) {
        return patientService.getPatientByMrn(mrn);
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyAuthority('PATIENT', 'RECEPTION', 'CLINICIAN', 'ADMIN')")
    public PatientResponseDto getMyProfile() {
        return patientService.getMyProfile();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('RECEPTION', 'ADMIN','PATIENT')")
    public PatientResponseDto registerPatient(@Valid @RequestBody PatientRequestDto request) {
        return patientService.registerPatient(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('RECEPTION', 'ADMIN')")
    public PatientResponseDto updatePatient(@PathVariable Long id, @Valid @RequestBody PatientRequestDto request) {
        return patientService.updatePatient(id, request);
    }

    @PatchMapping("/{id}/deactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyAuthority('RECEPTION', 'ADMIN')")
    public void deactivatePatient(@PathVariable Long id) {
        patientService.deactivatePatient(id);
    }
}