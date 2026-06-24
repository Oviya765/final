package com.HospitalManagement.controller;

import com.HospitalManagement.config.AuthenticationFilter;
import com.HospitalManagement.config.SecurityConfig;
import com.HospitalManagement.exception.GlobalExceptionHandler;
import com.HospitalManagement.exception.ResourceNotFoundException;
import com.HospitalManagement.requestdto.ReportRequestDto;
import com.HospitalManagement.responsedto.ReportResponseDto;
import com.HospitalManagement.service.JwtService;
import com.HospitalManagement.service.ReportService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ReportController.class)
@Import({SecurityConfig.class, AuthenticationFilter.class, GlobalExceptionHandler.class})
@DisplayName("Report Controller Tests")
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService reportService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private AuthenticationProvider authenticationProvider;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private ReportResponseDto reportResponseDto;
    private ReportRequestDto reportRequestDto;

    @BeforeEach
    void setUp() {
        objectMapper.registerModule(new JavaTimeModule());
        reportResponseDto = new ReportResponseDto(
                1L, "MONTHLY_FINANCIAL", "{}", "{}", 2L, "Admin User", LocalDateTime.now(), "http://reports/1"
        );
        reportRequestDto = new ReportRequestDto(
                "MONTHLY_FINANCIAL", "{}", "{}", LocalDateTime.now(), "http://reports/1"
        );
    }

    @Test
    @DisplayName("Should get all reports when authorized as ADMIN")
    @WithMockUser(authorities = "ADMIN")
    void testGetAllReports() throws Exception {
        when(reportService.getAllReports()).thenReturn(Arrays.asList(reportResponseDto));

        mockMvc.perform(get("/api/v1/reports")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].reportId", is(1)))
                .andExpect(jsonPath("$[0].scope", is("MONTHLY_FINANCIAL")));

        verify(reportService, times(1)).getAllReports();
    }

    @Test
    @DisplayName("Should get report by ID when authorized as FINANCE_OFFICER")
    @WithMockUser(authorities = "FINANCE_OFFICER")
    void testGetReportById() throws Exception {
        when(reportService.getReportById(1L)).thenReturn(reportResponseDto);

        mockMvc.perform(get("/api/v1/reports/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reportId", is(1)));

        verify(reportService, times(1)).getReportById(1L);
    }

    @Test
    @DisplayName("Should return 404 when report is not found")
    @WithMockUser(authorities = "ADMIN")
    void testGetReportById_NotFound() throws Exception {
        when(reportService.getReportById(999L)).thenThrow(new ResourceNotFoundException("Report not found"));

        mockMvc.perform(get("/api/v1/reports/999")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        verify(reportService, times(1)).getReportById(999L);
    }

    @Test
    @DisplayName("Should create report successfully when authorized as ADMIN")
    @WithMockUser(authorities = "ADMIN")
    void testCreateReport() throws Exception {
        when(reportService.createReport(any(ReportRequestDto.class))).thenReturn(reportResponseDto);

        mockMvc.perform(post("/api/v1/reports")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reportRequestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reportId", is(1)));

        verify(reportService, times(1)).createReport(any(ReportRequestDto.class));
    }

    @Test
    @DisplayName("Should return 400 when creating report with blank scope")
    @WithMockUser(authorities = "ADMIN")
    void testCreateReport_InvalidData() throws Exception {
        ReportRequestDto invalidRequest = new ReportRequestDto(
                "", "{}", "{}", LocalDateTime.now(), "http://reports/1"
        );

        mockMvc.perform(post("/api/v1/reports")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", is("Validation failed")));

        verify(reportService, never()).createReport(any());
    }

    @Test
    @DisplayName("Should update report successfully when authorized as ADMIN")
    @WithMockUser(authorities = "ADMIN")
    void testUpdateReport() throws Exception {
        when(reportService.updateReport(eq(1L), any(ReportRequestDto.class))).thenReturn(reportResponseDto);

        mockMvc.perform(put("/api/v1/reports/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reportRequestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reportId", is(1)));

        verify(reportService, times(1)).updateReport(eq(1L), any(ReportRequestDto.class));
    }

    @Test
    @DisplayName("Should delete report successfully when authorized as ADMIN")
    @WithMockUser(authorities = "ADMIN")
    void testDeleteReport() throws Exception {
        doNothing().when(reportService).deleteReport(1L);

        mockMvc.perform(delete("/api/v1/reports/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(reportService, times(1)).deleteReport(1L);
    }

    @Test
    @DisplayName("Should return 403 Forbidden when PATIENT tries to view reports")
    @WithMockUser(authorities = "PATIENT")
    void testSecurity_PatientAccessDenied() throws Exception {
        mockMvc.perform(get("/api/v1/reports")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verify(reportService, never()).getAllReports();
    }

    @Test
    @DisplayName("Should return 403 Forbidden when FINANCE_OFFICER tries to create a report")
    @WithMockUser(authorities = "FINANCE_OFFICER")
    void testSecurity_FinanceOfficerCreateDenied() throws Exception {
        mockMvc.perform(post("/api/v1/reports")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reportRequestDto)))
                .andExpect(status().isForbidden());

        verify(reportService, never()).createReport(any());
    }
}
