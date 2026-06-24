package com.HospitalManagement.controller;

import com.HospitalManagement.config.AuthenticationFilter;
import com.HospitalManagement.config.SecurityConfig;
import com.HospitalManagement.exception.BadRequestException;
import com.HospitalManagement.exception.GlobalExceptionHandler;
import com.HospitalManagement.exception.ResourceNotFoundException;
import com.HospitalManagement.requestdto.PharmacyRequestDto;
import com.HospitalManagement.responsedto.DispenseResponseDto;
import com.HospitalManagement.service.JwtService;
import com.HospitalManagement.service.PharmacyService;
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

import java.time.LocalDateTime;
import java.util.Arrays;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = PharmacyController.class)
@Import({SecurityConfig.class, AuthenticationFilter.class, GlobalExceptionHandler.class})
@DisplayName("Pharmacy Controller Tests")
class PharmacyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PharmacyService pharmacyService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private AuthenticationProvider authenticationProvider;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private DispenseResponseDto dispenseResponseDto;
    private PharmacyRequestDto pharmacyRequestDto;

    @BeforeEach
    void setUp() {
        objectMapper.registerModule(new JavaTimeModule());
        dispenseResponseDto = new DispenseResponseDto(
                1L, 10L, 5L, "Amoxicillin", "BATCH-XYZ",
                12L, "Jane Doe", 2L, "Pharmacist Bob",
                20, LocalDateTime.now(), "DISPENSED"
        );
        pharmacyRequestDto = new PharmacyRequestDto(
                null, null, null, null, null, null, null,
                null, 20, null, null, null, null, null,
                10L, 5L, 2L, null, null, "Dispense notes"
        );
    }

    @Test
    @DisplayName("Should get all dispense records when authorized")
    @WithMockUser(authorities = "PHARMACIST")
    void testGetAllDispenseRecords() throws Exception {
        when(pharmacyService.getAllDispenseRecords()).thenReturn(Arrays.asList(dispenseResponseDto));

        mockMvc.perform(get("/api/v1/pharmacist/dispense-records")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].dispenseId", is(1)))
                .andExpect(jsonPath("$[0].medicationName", is("Amoxicillin")));

        verify(pharmacyService, times(1)).getAllDispenseRecords();
    }

    @Test
    @DisplayName("Should get dispense record by ID when authorized")
    @WithMockUser(authorities = "ADMIN")
    void testGetDispenseRecordById() throws Exception {
        when(pharmacyService.getDispenseRecordById(1L)).thenReturn(dispenseResponseDto);

        mockMvc.perform(get("/api/v1/pharmacist/dispense-records/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dispenseId", is(1)))
                .andExpect(jsonPath("$.status", is("DISPENSED")));

        verify(pharmacyService, times(1)).getDispenseRecordById(1L);
    }

    @Test
    @DisplayName("Should return 404 when dispense record is not found")
    @WithMockUser(authorities = "PHARMACIST")
    void testGetDispenseRecordById_NotFound() throws Exception {
        when(pharmacyService.getDispenseRecordById(999L)).thenThrow(new ResourceNotFoundException("Dispense record not found"));

        mockMvc.perform(get("/api/v1/pharmacist/dispense-records/999")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        verify(pharmacyService, times(1)).getDispenseRecordById(999L);
    }

    @Test
    @DisplayName("Should get dispense records by prescription ID")
    @WithMockUser(authorities = "PHARMACIST")
    void testGetDispenseRecordsByPrescription() throws Exception {
        when(pharmacyService.getDispenseRecordsByPrescription(10L)).thenReturn(Arrays.asList(dispenseResponseDto));

        mockMvc.perform(get("/api/v1/pharmacist/prescriptions/10/dispense-records")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].prescriptionId", is(10)));

        verify(pharmacyService, times(1)).getDispenseRecordsByPrescription(10L);
    }

    @Test
    @DisplayName("Should dispense prescription successfully")
    @WithMockUser(authorities = "PHARMACIST")
    void testDispensePrescription() throws Exception {
        when(pharmacyService.dispensePrescription(any(PharmacyRequestDto.class))).thenReturn(dispenseResponseDto);

        mockMvc.perform(post("/api/v1/pharmacist/dispense")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(pharmacyRequestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dispenseId", is(1)));

        verify(pharmacyService, times(1)).dispensePrescription(any(PharmacyRequestDto.class));
    }

    @Test
    @DisplayName("Should return 400 Bad Request when dispensing fails due to insufficient stock")
    @WithMockUser(authorities = "PHARMACIST")
    void testDispensePrescription_InsufficientStock() throws Exception {
        when(pharmacyService.dispensePrescription(any(PharmacyRequestDto.class)))
                .thenThrow(new BadRequestException("Insufficient stock to dispense requested quantity"));

        mockMvc.perform(post("/api/v1/pharmacist/dispense")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(pharmacyRequestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", is("Insufficient stock to dispense requested quantity")));

        verify(pharmacyService, times(1)).dispensePrescription(any(PharmacyRequestDto.class));
    }

    @Test
    @DisplayName("Should return 404 when dispensing a non-existing prescription")
    @WithMockUser(authorities = "PHARMACIST")
    void testDispensePrescription_PrescriptionNotFound() throws Exception {
        when(pharmacyService.dispensePrescription(any(PharmacyRequestDto.class)))
                .thenThrow(new ResourceNotFoundException("Prescription not found"));

        mockMvc.perform(post("/api/v1/pharmacist/dispense")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(pharmacyRequestDto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", is("Prescription not found")));

        verify(pharmacyService, times(1)).dispensePrescription(any(PharmacyRequestDto.class));
    }

    @Test
    @DisplayName("Should return 403 Forbidden when unauthorized role tries to dispense")
    @WithMockUser(authorities = "PATIENT")
    void testSecurity_AccessDenied() throws Exception {
        mockMvc.perform(post("/api/v1/pharmacist/dispense")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(pharmacyRequestDto)))
                .andExpect(status().isForbidden());

        verify(pharmacyService, never()).dispensePrescription(any());
    }
}
