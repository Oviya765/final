package com.HospitalManagement.repository;

import com.HospitalManagement.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {

    Optional<Patient> findByMrn(String mrn);

    boolean existsByMrn(String mrn);

    Optional<Patient> findFirstByNameIgnoreCaseAndDobAndPrimaryContact(
            String name,
            LocalDate dob,
            String primaryContact
    );
    Optional<Patient> findFirstByPrimaryContactAndStatus(String primaryContact, String status);

    Optional<Patient> findFirstByContactInfoJsonContaining(String email);
    @Query(value = """
          SELECT *
          FROM patients p
          WHERE LOWER(JSON_UNQUOTE(JSON_EXTRACT(p.contact_info_json, '$.email'))) = LOWER(:email)
            AND UPPER(p.status) = 'ACTIVE'
          ORDER BY p.patient_id DESC
          LIMIT 1
          """, nativeQuery = true)
    Optional<Patient> findLatestActiveByContactEmail(@Param("email") String email);
}