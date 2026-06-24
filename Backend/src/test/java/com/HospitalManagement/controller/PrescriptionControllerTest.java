package com.HospitalManagement.controller;

import com.HospitalManagement.config.AuthenticationFilter;
import com.HospitalManagement.config.SecurityConfig;
import com.HospitalManagement.entity.User;
import com.HospitalManagement.enums.PrescriptionStatus;
import com.HospitalManagement.enums.Roles;
import com.HospitalManagement.exception.GlobalExceptionHandler;
import com.HospitalManagement.requestdto.PrescriptionRequestDto;
import com.HospitalManagement.responsedto.PrescriptionResponseDto;
import com.HospitalManagement.service.AuthService;
import com.HospitalManagement.service.JwtService;
import com.HospitalManagement.service.PatientService;
import com.HospitalManagement.service.PrescriptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = PrescriptionController.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = GlobalExceptionHandler.class))
@Import({SecurityConfig.class, AuthenticationFilter.class})
@DisplayName("Prescription Controller Tests")
class PrescriptionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PrescriptionService prescriptionService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private PatientService patientService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private AuthenticationProvider authenticationProvider;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private PrescriptionRequestDto prescriptionRequestDto;
    private PrescriptionResponseDto prescriptionResponseDto;
    private LocalDateTime now;

    @BeforeEach
    void setUp() {
	now = LocalDateTime.now();

	prescriptionRequestDto = new PrescriptionRequestDto(
		1L,
		1L,
		1L,
		"500mg",
		"Twice daily",
		10,
		20,
		2,
		"Oral",
		"After meals",
		PrescriptionStatus.DRAFT
	);

	prescriptionResponseDto = new PrescriptionResponseDto(
		1L,
		1L,
		1L,
		"John Doe",
		1L,
		"Dr. Smith",
		1L,
		"Aspirin",
		"500mg",
		"Twice daily",
		10,
		20,
		2,
		"Oral",
		"After meals",
		PrescriptionStatus.DRAFT,
		now
	);
    }

    @Test
    @DisplayName("Should get all prescriptions")
    @WithMockUser(authorities = "CLINICIAN")
    void testGetAllPrescriptions() throws Exception {
	List<PrescriptionResponseDto> prescriptions = Arrays.asList(prescriptionResponseDto);
	when(prescriptionService.getAllPrescriptions()).thenReturn(prescriptions);

	mockMvc.perform(get("/api/v1/prescriptions")
		.contentType(MediaType.APPLICATION_JSON))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$", hasSize(1)))
		.andExpect(jsonPath("$[0].rxId", is(1)))
		.andExpect(jsonPath("$[0].dosage", is("500mg")))
		.andExpect(jsonPath("$[0].status", is("DRAFT")));

	verify(prescriptionService, times(1)).getAllPrescriptions();
    }

    @Test
    @DisplayName("Should get prescription by ID")
    @WithMockUser(authorities = "CLINICIAN")
    void testGetPrescriptionById() throws Exception {
	User clinician = new User();
	clinician.setEmail("clinician@clinic.com");
	clinician.setRole(Roles.CLINICIAN);
	when(authService.getAuthenticatedUser()).thenReturn(clinician);
	when(prescriptionService.getPrescriptionById(1L)).thenReturn(prescriptionResponseDto);

	mockMvc.perform(get("/api/v1/prescriptions/1")
		.contentType(MediaType.APPLICATION_JSON))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.rxId", is(1)))
		.andExpect(jsonPath("$.patientName", is("John Doe")))
		.andExpect(jsonPath("$.medicationName", is("Aspirin")))
		.andExpect(jsonPath("$.frequency", is("Twice daily")));

	verify(prescriptionService, times(1)).getPrescriptionById(1L);
    }

    @Test
    @DisplayName("Should create prescription successfully")
    @WithMockUser(authorities = "CLINICIAN")
    void testCreatePrescription() throws Exception {
	when(prescriptionService.createPrescription(org.mockito.ArgumentMatchers.any(PrescriptionRequestDto.class)))
		.thenReturn(prescriptionResponseDto);

	mockMvc.perform(post("/api/v1/prescriptions")
		.contentType(MediaType.APPLICATION_JSON)
		.content(objectMapper.writeValueAsString(prescriptionRequestDto)))
		.andExpect(status().isCreated())
		.andExpect(jsonPath("$.rxId", is(1)))
		.andExpect(jsonPath("$.dosage", is("500mg")))
		.andExpect(jsonPath("$.status", is("DRAFT")));

	verify(prescriptionService, times(1)).createPrescription(org.mockito.ArgumentMatchers.any(PrescriptionRequestDto.class));
    }

    @Test
    @DisplayName("Should update prescription successfully")
    @WithMockUser(authorities = "CLINICIAN")
    void testUpdatePrescription() throws Exception {
	PrescriptionRequestDto updateDto = new PrescriptionRequestDto(
		1L, 1L, 1L, "1000mg", "Three times daily", 15, 30, 3, "Oral", "Updated notes", PrescriptionStatus.DRAFT
	);

	PrescriptionResponseDto updatedResponse = new PrescriptionResponseDto(
		1L, 1L, 1L, "John Doe", 1L, "Dr. Smith", 1L, "Aspirin",
		"1000mg", "Three times daily", 15, 30, 3, "Oral", "Updated notes", PrescriptionStatus.DRAFT, now
	);

	when(prescriptionService.updatePrescription(1L, updateDto)).thenReturn(updatedResponse);

	mockMvc.perform(put("/api/v1/prescriptions/1")
		.contentType(MediaType.APPLICATION_JSON)
		.content(objectMapper.writeValueAsString(updateDto)))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.dosage", is("1000mg")))
		.andExpect(jsonPath("$.frequency", is("Three times daily")));

	verify(prescriptionService, times(1)).updatePrescription(1L, updateDto);
    }

    @Test
    @DisplayName("Should update prescription status")
    @WithMockUser(authorities = "CLINICIAN")
    void testUpdatePrescriptionStatus() throws Exception {
	PrescriptionRequestDto statusUpdateDto = new PrescriptionRequestDto(
		1L, 1L, 1L, "500mg", "Twice daily", 10, 20, 2, "Oral", "After meals", PrescriptionStatus.ISSUED
	);

	PrescriptionResponseDto issuedResponse = new PrescriptionResponseDto(
		1L, 1L, 1L, "John Doe", 1L, "Dr. Smith", 1L, "Aspirin",
		"500mg", "Twice daily", 10, 20, 2, "Oral", "After meals", PrescriptionStatus.ISSUED, now
	);

	when(prescriptionService.updatePrescription(1L, statusUpdateDto)).thenReturn(issuedResponse);

	mockMvc.perform(patch("/api/v1/prescriptions/status/1")
		.contentType(MediaType.APPLICATION_JSON)
		.content(objectMapper.writeValueAsString(statusUpdateDto)))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.status", is("ISSUED")));

	verify(prescriptionService, times(1)).updatePrescription(1L, statusUpdateDto);
    }

    @Test
    @DisplayName("Should delete prescription")
    @WithMockUser(authorities = "ADMIN")
    void testDeletePrescription() throws Exception {
	doNothing().when(prescriptionService).deletePrescription(1L);

	mockMvc.perform(delete("/api/v1/prescriptions/1")
		.contentType(MediaType.APPLICATION_JSON))
		.andExpect(status().isNoContent());

	verify(prescriptionService, times(1)).deletePrescription(1L);
    }

    @Test
    @DisplayName("Should return 403 when non-ADMIN tries to delete prescription")
    @WithMockUser(authorities = "CLINICIAN")
    void testDeletePrescriptionForbidden() throws Exception {
	mockMvc.perform(delete("/api/v1/prescriptions/1")
		.contentType(MediaType.APPLICATION_JSON))
		.andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should deny access when unauthenticated user tries to get prescriptions")
    void testGetPrescriptionsUnauthorized() throws Exception {
	mockMvc.perform(get("/api/v1/prescriptions")
		.contentType(MediaType.APPLICATION_JSON))
		.andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should return 403 when PATIENT tries to create prescription")
    @WithMockUser(authorities = "PATIENT")
    void testCreatePrescriptionForbidden() throws Exception {
	mockMvc.perform(post("/api/v1/prescriptions")
		.contentType(MediaType.APPLICATION_JSON)
		.content(objectMapper.writeValueAsString(prescriptionRequestDto)))
		.andExpect(status().isForbidden());
    }
}
