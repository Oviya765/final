package com.HospitalManagement.controller;

import com.HospitalManagement.config.AuthenticationFilter;
import com.HospitalManagement.config.SecurityConfig;
import com.HospitalManagement.exception.GlobalExceptionHandler;
import com.HospitalManagement.exception.ResourceNotFoundException;
import com.HospitalManagement.requestdto.PatientRequestDto;
import com.HospitalManagement.responsedto.PatientResponseDto;
import com.HospitalManagement.service.JwtService;
import com.HospitalManagement.service.PatientService;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = PatientController.class)
@Import({SecurityConfig.class, AuthenticationFilter.class, GlobalExceptionHandler.class})
@DisplayName("Patient Controller Tests")
class PatientControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PatientService patientService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private AuthenticationProvider authenticationProvider;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private PatientResponseDto patientResponseDto;
    private PatientRequestDto patientRequestDto;

    @BeforeEach
    void setUp() {
        objectMapper.registerModule(new JavaTimeModule());
        patientResponseDto = new PatientResponseDto(
                1L, "MRN-1001", "Jane Doe", LocalDate.of(1995, 6, 12),
                "FEMALE", "{\"phone\":\"12345\"}", "{\"street\":\"Main St\"}",
                "1234567890", "INS-777", "ACTIVE",
                LocalDateTime.now(), LocalDateTime.now()
        );
        patientRequestDto = new PatientRequestDto(
                "Jane Doe", LocalDate.of(1995, 6, 12), "FEMALE",
                "{\"phone\":\"12345\"}", "{\"street\":\"Main St\"}",
                "1234567890", "INS-777", "ACTIVE"
        );
    }

    @Test
    @DisplayName("Should get all patients when authorized")
    @WithMockUser(authorities = "ADMIN")
    void testGetAllPatients() throws Exception {
        when(patientService.getAllPatients()).thenReturn(Arrays.asList(patientResponseDto));

        mockMvc.perform(get("/api/v1/patients")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].patientId", is(1)))
                .andExpect(jsonPath("$[0].name", is("Jane Doe")));

        verify(patientService, times(1)).getAllPatients();
    }

    @Test
    @DisplayName("Should get patient by ID when authorized")
    @WithMockUser(authorities = "ADMIN")
    void testGetPatientById() throws Exception {
        when(patientService.getPatientById(1L)).thenReturn(patientResponseDto);

        mockMvc.perform(get("/api/v1/patients/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientId", is(1)))
                .andExpect(jsonPath("$.mrn", is("MRN-1001")))
                .andExpect(jsonPath("$.name", is("Jane Doe")));

        verify(patientService, times(1)).getPatientById(1L);
    }

    @Test
    @DisplayName("Should return 404 when patient is not found")
    @WithMockUser(authorities = "ADMIN")
    void testGetPatientById_NotFound() throws Exception {
        when(patientService.getPatientById(999L)).thenThrow(new ResourceNotFoundException("Patient not found with id 999"));

        mockMvc.perform(get("/api/v1/patients/999")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", is("Patient not found with id 999")));

        verify(patientService, times(1)).getPatientById(999L);
    }

    @Test
    @DisplayName("Should get patient by MRN when authorized")
    @WithMockUser(authorities = "ADMIN")
    void testGetPatientByMrn() throws Exception {
        when(patientService.getPatientByMrn("MRN-1001")).thenReturn(patientResponseDto);

        mockMvc.perform(get("/api/v1/patients/mrn/MRN-1001")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mrn", is("MRN-1001")));

        verify(patientService, times(1)).getPatientByMrn("MRN-1001");
    }

    @Test
    @DisplayName("Should get current patient profile")
    @WithMockUser(authorities = "PATIENT")
    void testGetMyProfile() throws Exception {
        when(patientService.getMyProfile()).thenReturn(patientResponseDto);

        mockMvc.perform(get("/api/v1/patients/me")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Jane Doe")));

        verify(patientService, times(1)).getMyProfile();
    }

    @Test
    @DisplayName("Should register new patient successfully")
    @WithMockUser(authorities = "RECEPTION")
    void testRegisterPatient() throws Exception {
        when(patientService.registerPatient(any(PatientRequestDto.class))).thenReturn(patientResponseDto);

        mockMvc.perform(post("/api/v1/patients")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(patientRequestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.patientId", is(1)))
                .andExpect(jsonPath("$.name", is("Jane Doe")));

        verify(patientService, times(1)).registerPatient(any(PatientRequestDto.class));
    }

    @Test
    @DisplayName("Should return 400 when registering patient with future DOB")
    @WithMockUser(authorities = "RECEPTION")
    void testRegisterPatient_InvalidDob() throws Exception {
        PatientRequestDto invalidRequest = new PatientRequestDto(
                "Jane Doe", LocalDate.now().plusDays(1), "FEMALE",
                "phone", "address", "1234567890", "INS-777", "ACTIVE"
        );

        mockMvc.perform(post("/api/v1/patients")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", is("Validation failed")));

        verify(patientService, never()).registerPatient(any());
    }

    @Test
    @DisplayName("Should update patient successfully")
    @WithMockUser(authorities = "ADMIN")
    void testUpdatePatient() throws Exception {
        when(patientService.updatePatient(eq(1L), any(PatientRequestDto.class))).thenReturn(patientResponseDto);

        mockMvc.perform(put("/api/v1/patients/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(patientRequestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Jane Doe")));

        verify(patientService, times(1)).updatePatient(eq(1L), any(PatientRequestDto.class));
    }

    @Test
    @DisplayName("Should deactivate patient successfully")
    @WithMockUser(authorities = "ADMIN")
    void testDeactivatePatient() throws Exception {
        doNothing().when(patientService).deactivatePatient(1L);

        mockMvc.perform(patch("/api/v1/patients/1/deactivate")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(patientService, times(1)).deactivatePatient(1L);
    }

    @Test
    @DisplayName("Should return 403 Forbidden when unauthorized role accesses all patients")
    @WithMockUser(authorities = "PATIENT")
    void testSecurity_AccessDenied() throws Exception {
        mockMvc.perform(get("/api/v1/patients")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verify(patientService, never()).getAllPatients();
    }
}
