package com.HospitalManagement.controller;

import com.HospitalManagement.config.AuthenticationFilter;
import com.HospitalManagement.config.SecurityConfig;
import com.HospitalManagement.enums.MedicationStatus;
import com.HospitalManagement.exception.BadRequestException;
import com.HospitalManagement.exception.GlobalExceptionHandler;
import com.HospitalManagement.exception.ResourceNotFoundException;
import com.HospitalManagement.requestdto.PharmacyRequestDto;
import com.HospitalManagement.responsedto.MedicationResponseDto;
import com.HospitalManagement.service.JwtService;
import com.HospitalManagement.service.MedicationMasterService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = MedicationMasterController.class)
@Import({SecurityConfig.class, AuthenticationFilter.class, GlobalExceptionHandler.class})
@DisplayName("MedicationMaster Controller Tests")
class MedicationMasterControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MedicationMasterService medicationService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private AuthenticationProvider authenticationProvider;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private MedicationResponseDto medicationResponseDto;
    private PharmacyRequestDto pharmacyRequestDto;

    @BeforeEach
    void setUp() {
        objectMapper.registerModule(new JavaTimeModule());
        medicationResponseDto = new MedicationResponseDto(
                1L, "MED-001", "Amoxicillin", "Capsule", "500mg", "J01CA04", false, MedicationStatus.ACTIVE
        );
        pharmacyRequestDto = new PharmacyRequestDto(
                1L, "MED-001", "Amoxicillin", "Capsule", "500mg", "J01CA04", false,
                "BATCH-XYZ", 50, "CAPSULE", null, "Aisle-1", 10.0, null, null, null, null, null, null, null
        );
    }

    @Test
    @DisplayName("Should get all medications when authorized")
    @WithMockUser(authorities = "CLINICIAN")
    void testGetAllMedications() throws Exception {
        when(medicationService.getAllMedications(null)).thenReturn(Arrays.asList(medicationResponseDto));

        mockMvc.perform(get("/api/v1/medications")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].medId", is(1)))
                .andExpect(jsonPath("$[0].name", is("Amoxicillin")));

        verify(medicationService, times(1)).getAllMedications(null);
    }

    @Test
    @DisplayName("Should get filtered medications with search query")
    @WithMockUser(authorities = "PHARMACIST")
    void testGetAllMedications_WithSearch() throws Exception {
        when(medicationService.getAllMedications("Amox")).thenReturn(Arrays.asList(medicationResponseDto));

        mockMvc.perform(get("/api/v1/medications?search=Amox")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        verify(medicationService, times(1)).getAllMedications("Amox");
    }

    @Test
    @DisplayName("Should get medication by ID when authorized")
    @WithMockUser(authorities = "ADMIN")
    void testGetMedicationById() throws Exception {
        when(medicationService.getMedicationById(1L)).thenReturn(medicationResponseDto);

        mockMvc.perform(get("/api/v1/medications/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.medId", is(1)))
                .andExpect(jsonPath("$.code", is("MED-001")));

        verify(medicationService, times(1)).getMedicationById(1L);
    }

    @Test
    @DisplayName("Should return 404 when medication is not found")
    @WithMockUser(authorities = "CLINICIAN")
    void testGetMedicationById_NotFound() throws Exception {
        when(medicationService.getMedicationById(999L)).thenThrow(new ResourceNotFoundException("Medication not found"));

        mockMvc.perform(get("/api/v1/medications/999")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        verify(medicationService, times(1)).getMedicationById(999L);
    }

    @Test
    @DisplayName("Should create medication successfully when authorized")
    @WithMockUser(authorities = "PHARMACIST")
    void testCreateMedication() throws Exception {
        when(medicationService.createMedication(any(PharmacyRequestDto.class))).thenReturn(medicationResponseDto);

        mockMvc.perform(post("/api/v1/medications")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(pharmacyRequestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.medId", is(1)));

        verify(medicationService, times(1)).createMedication(any(PharmacyRequestDto.class));
    }

    @Test
    @DisplayName("Should return 400 when medication creation fails validation")
    @WithMockUser(authorities = "PHARMACIST")
    void testCreateMedication_BadRequest() throws Exception {
        when(medicationService.createMedication(any(PharmacyRequestDto.class)))
                .thenThrow(new BadRequestException("Medication code already exists"));

        mockMvc.perform(post("/api/v1/medications")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(pharmacyRequestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", is("Medication code already exists")));

        verify(medicationService, times(1)).createMedication(any(PharmacyRequestDto.class));
    }

    @Test
    @DisplayName("Should update medication successfully when authorized")
    @WithMockUser(authorities = "ADMIN")
    void testUpdateMedication() throws Exception {
        when(medicationService.updateMedication(eq(1L), any(PharmacyRequestDto.class))).thenReturn(medicationResponseDto);

        mockMvc.perform(put("/api/v1/medications/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(pharmacyRequestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.medId", is(1)));

        verify(medicationService, times(1)).updateMedication(eq(1L), any(PharmacyRequestDto.class));
    }

    @Test
    @DisplayName("Should delete medication successfully when authorized")
    @WithMockUser(authorities = "ADMIN")
    void testDeleteMedication() throws Exception {
        doNothing().when(medicationService).deleteMedication(1L);

        mockMvc.perform(delete("/api/v1/medications/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(medicationService, times(1)).deleteMedication(1L);
    }

    @Test
    @DisplayName("Should return 403 Forbidden when unauthorized role accesses medications")
    @WithMockUser(authorities = "PATIENT")
    void testSecurity_AccessDenied() throws Exception {
        mockMvc.perform(get("/api/v1/medications")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verify(medicationService, never()).getAllMedications(any());
    }
}
