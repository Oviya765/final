package com.HospitalManagement.controller;

import com.HospitalManagement.config.AuthenticationFilter;
import com.HospitalManagement.config.SecurityConfig;
import com.HospitalManagement.enums.AppointmentStatus;
import com.HospitalManagement.enums.Roles;
import com.HospitalManagement.exception.GlobalExceptionHandler;
import com.HospitalManagement.requestdto.AppointmentRequestDto;
import com.HospitalManagement.responsedto.AppointmentResponseDto;
import com.HospitalManagement.responsedto.UserResponseDto;
import com.HospitalManagement.service.AppointmentService;
import com.HospitalManagement.service.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = AppointmentController.class)
@Import({SecurityConfig.class, AuthenticationFilter.class, GlobalExceptionHandler.class})
@DisplayName("Appointment Controller Tests")
class AppointmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AppointmentService appointmentService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private AuthenticationProvider authenticationProvider;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private AppointmentRequestDto appointmentRequestDto;
    private AppointmentResponseDto appointmentResponseDto;
    private UserResponseDto userResponseDto;
    private LocalDateTime futureStart;
    private LocalDateTime futureEnd;

    @BeforeEach
    void setUp() {
        futureStart = LocalDateTime.now().plusDays(1);
        futureEnd = futureStart.plusHours(1);

        appointmentRequestDto = new AppointmentRequestDto(
                1L,
                2L,
                "Cardiology",
                "Consultation",
                futureStart,
                futureEnd,
                AppointmentStatus.SCHEDULED,
                3L
        );

        appointmentResponseDto = new AppointmentResponseDto(
                1L,
                1L,
                "MRN123",
                "John Doe",
                2L,
                "Dr. Smith",
                "Cardiology",
                "Consultation",
                futureStart,
                futureEnd,
                AppointmentStatus.SCHEDULED,
                3L,
                "Receptionist User",
                LocalDateTime.now()
        );

        userResponseDto = new UserResponseDto(
                2L,
                "Dr. Smith",
                "smith@clinic.com",
                "1234567890",
                "CLINICIAN",
                "ACTIVE",
                LocalDateTime.now(),
                LocalDateTime.now()
        );
    }

    @Test
    @DisplayName("1. Should get all appointments successfully for authorized roles")
    @WithMockUser(authorities = "RECEPTION")
    void testGetAllAppointments_Success() throws Exception {
        List<AppointmentResponseDto> appointments = Arrays.asList(appointmentResponseDto);
        when(appointmentService.getAllAppointments()).thenReturn(appointments);

        mockMvc.perform(get("/api/v1/appointments")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].apptId", is(1)))
                .andExpect(jsonPath("$[0].patientName", is("John Doe")))
                .andExpect(jsonPath("$[0].department", is("Cardiology")));

        verify(appointmentService, times(1)).getAllAppointments();
    }

    @Test
    @DisplayName("2. Should deny access to get all appointments for unauthorized roles")
    @WithMockUser(authorities = "PATIENT")
    void testGetAllAppointments_Forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/appointments")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verify(appointmentService, never()).getAllAppointments();
    }

    @Test
    @DisplayName("3. Should get clinicians list successfully")
    @WithMockUser(authorities = "PATIENT")
    void testGetClinicians_Success() throws Exception {
        List<UserResponseDto> clinicians = Arrays.asList(userResponseDto);
        when(appointmentService.getClinicians()).thenReturn(clinicians);

        mockMvc.perform(get("/api/v1/appointments/clinicians")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].userId", is(2)))
                .andExpect(jsonPath("$[0].name", is("Dr. Smith")));

        verify(appointmentService, times(1)).getClinicians();
    }

    @Test
    @DisplayName("4. Should get appointment by ID successfully")
    @WithMockUser(authorities = "CLINICIAN")
    void testGetAppointmentById_Success() throws Exception {
        when(appointmentService.getAppointmentById(1L)).thenReturn(appointmentResponseDto);

        mockMvc.perform(get("/api/v1/appointments/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.apptId", is(1)))
                .andExpect(jsonPath("$.patientName", is("John Doe")));

        verify(appointmentService, times(1)).getAppointmentById(1L);
    }

    @Test
    @DisplayName("5. Should get appointments by patient ID successfully")
    @WithMockUser(authorities = "RECEPTION")
    void testGetAppointmentsByPatient_Success() throws Exception {
        List<AppointmentResponseDto> appointments = Arrays.asList(appointmentResponseDto);
        when(appointmentService.getAppointmentsByPatient(1L)).thenReturn(appointments);

        mockMvc.perform(get("/api/v1/appointments/patient/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].patientId", is(1)));

        verify(appointmentService, times(1)).getAppointmentsByPatient(1L);
    }

    @Test
    @DisplayName("6. Should get clinician appointments by date range successfully")
    @WithMockUser(authorities = "ADMIN")
    void testGetClinicianAppointments_Success() throws Exception {
        List<AppointmentResponseDto> appointments = Arrays.asList(appointmentResponseDto);
        when(appointmentService.getClinicianAppointments(eq(2L), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(appointments);

        mockMvc.perform(get("/api/v1/appointments/clinician/2")
                .param("from", "2026-06-24T00:00:00")
                .param("to", "2026-06-24T23:59:59")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        verify(appointmentService, times(1)).getClinicianAppointments(eq(2L), any(LocalDateTime.class), any(LocalDateTime.class));
    }

    @Test
    @DisplayName("7. Should create appointment successfully")
    @WithMockUser(authorities = "RECEPTION")
    void testCreateAppointment_Success() throws Exception {
        when(appointmentService.createAppointment(any(AppointmentRequestDto.class))).thenReturn(appointmentResponseDto);

        mockMvc.perform(post("/api/v1/appointments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(appointmentRequestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.apptId", is(1)))
                .andExpect(jsonPath("$.status", is("SCHEDULED")));

        verify(appointmentService, times(1)).createAppointment(any(AppointmentRequestDto.class));
    }

    @Test
    @DisplayName("8. Should update appointment successfully")
    @WithMockUser(authorities = "ADMIN")
    void testUpdateAppointment_Success() throws Exception {
        when(appointmentService.updateAppointment(eq(1L), any(AppointmentRequestDto.class))).thenReturn(appointmentResponseDto);

        mockMvc.perform(put("/api/v1/appointments/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(appointmentRequestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.apptId", is(1)));

        verify(appointmentService, times(1)).updateAppointment(eq(1L), any(AppointmentRequestDto.class));
    }

    @Test
    @DisplayName("9. Should check-in appointment successfully")
    @WithMockUser(authorities = "RECEPTION")
    void testCheckInAppointment_Success() throws Exception {
        AppointmentResponseDto checkedInResponse = new AppointmentResponseDto(
                1L, 1L, "MRN123", "John Doe", 2L, "Dr. Smith", "Cardiology", "Consultation",
                futureStart, futureEnd, AppointmentStatus.CHECKED_IN, 3L, "Receptionist User", LocalDateTime.now()
        );
        when(appointmentService.checkInAppointment(1L)).thenReturn(checkedInResponse);

        mockMvc.perform(patch("/api/v1/appointments/1/check-in")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CHECKED_IN")));

        verify(appointmentService, times(1)).checkInAppointment(1L);
    }

    @Test
    @DisplayName("10. Should complete appointment successfully")
    @WithMockUser(authorities = "CLINICIAN")
    void testCompleteAppointment_Success() throws Exception {
        AppointmentResponseDto completedResponse = new AppointmentResponseDto(
                1L, 1L, "MRN123", "John Doe", 2L, "Dr. Smith", "Cardiology", "Consultation",
                futureStart, futureEnd, AppointmentStatus.COMPLETED, 3L, "Receptionist User", LocalDateTime.now()
        );
        when(appointmentService.completeAppointment(1L)).thenReturn(completedResponse);

        mockMvc.perform(patch("/api/v1/appointments/1/complete")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("COMPLETED")));

        verify(appointmentService, times(1)).completeAppointment(1L);
    }

    @Test
    @DisplayName("11. Should cancel appointment successfully")
    @WithMockUser(authorities = "PATIENT")
    void testCancelAppointment_Success() throws Exception {
        AppointmentResponseDto cancelledResponse = new AppointmentResponseDto(
                1L, 1L, "MRN123", "John Doe", 2L, "Dr. Smith", "Cardiology", "Consultation",
                futureStart, futureEnd, AppointmentStatus.CANCELLED, 3L, "Receptionist User", LocalDateTime.now()
        );
        when(appointmentService.cancelAppointment(1L)).thenReturn(cancelledResponse);

        mockMvc.perform(patch("/api/v1/appointments/1/cancel")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELLED")));

        verify(appointmentService, times(1)).cancelAppointment(1L);
    }
}
