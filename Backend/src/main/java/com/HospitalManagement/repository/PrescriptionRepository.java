package com.HospitalManagement.repository;

import com.HospitalManagement.entity.Encounter;
import com.HospitalManagement.entity.Prescription;
import com.HospitalManagement.enums.PrescriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
    List<Prescription> findByEncounterAndStatus(Encounter encounter, PrescriptionStatus status);
    List<Prescription> findByPatientPatientIdOrderByIssuedAtDesc(Long patientId);
    long countByMedicationMedId(Long medId);
    void deleteByEncounter(Encounter encounter);
}