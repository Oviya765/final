package com.HospitalManagement.controller;

import com.HospitalManagement.config.AuthenticationFilter;
import com.HospitalManagement.config.SecurityConfig;
import com.HospitalManagement.enums.InvoiceStatus;
import com.HospitalManagement.exception.GlobalExceptionHandler;
import com.HospitalManagement.exception.ResourceNotFoundException;
import com.HospitalManagement.requestdto.InvoiceRequestDto;
import com.HospitalManagement.responsedto.InvoiceResponseDto;
import com.HospitalManagement.service.InvoiceService;
import com.HospitalManagement.service.JwtService;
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

@WebMvcTest(controllers = InvoiceController.class)
@Import({SecurityConfig.class, AuthenticationFilter.class, GlobalExceptionHandler.class})
@DisplayName("Invoice Controller Tests")
class InvoiceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InvoiceService invoiceService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private AuthenticationProvider authenticationProvider;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private InvoiceResponseDto invoiceResponseDto;
    private InvoiceRequestDto invoiceRequestDto;

    @BeforeEach
    void setUp() {
        objectMapper.registerModule(new JavaTimeModule());
        invoiceResponseDto = new InvoiceResponseDto(
                1L, 10L, "John Doe", 5L, "[]",
                100.0, 15.0, 115.0, LocalDateTime.now(), LocalDateTime.now().plusDays(30),
                InvoiceStatus.UNPAID
        );
        invoiceRequestDto = new InvoiceRequestDto(
                10L, 5L, "[]", 100.0, 15.0, 115.0,
                LocalDateTime.now(), LocalDateTime.now().plusDays(30), "UNPAID"
        );
    }

    @Test
    @DisplayName("Should create invoice successfully when authorized")
    @WithMockUser(authorities = "FINANCE_OFFICER")
    void testCreateInvoice() throws Exception {
        when(invoiceService.createInvoice(any(InvoiceRequestDto.class))).thenReturn(invoiceResponseDto);

        mockMvc.perform(post("/api/v1/finance/invoices")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invoiceRequestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.invoiceId", is(1)))
                .andExpect(jsonPath("$.patientName", is("John Doe")));

        verify(invoiceService, times(1)).createInvoice(any(InvoiceRequestDto.class));
    }

    @Test
    @DisplayName("Should return 400 when creating invoice with negative totalAmount")
    @WithMockUser(authorities = "FINANCE_OFFICER")
    void testCreateInvoice_InvalidData() throws Exception {
        InvoiceRequestDto invalidRequest = new InvoiceRequestDto(
                10L, 5L, "[]", 100.0, 15.0, -5.0,
                LocalDateTime.now(), LocalDateTime.now().plusDays(30), "UNPAID"
        );

        mockMvc.perform(post("/api/v1/finance/invoices")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", is("Validation failed")));

        verify(invoiceService, never()).createInvoice(any());
    }

    @Test
    @DisplayName("Should get all invoices when authorized")
    @WithMockUser(authorities = "FINANCE_OFFICER")
    void testGetAllInvoices() throws Exception {
        when(invoiceService.getAllInvoices()).thenReturn(Arrays.asList(invoiceResponseDto));

        mockMvc.perform(get("/api/v1/finance/invoices")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].invoiceId", is(1)));

        verify(invoiceService, times(1)).getAllInvoices();
    }

    @Test
    @DisplayName("Should get invoice by ID")
    @WithMockUser(authorities = "ADMIN")
    void testGetInvoice() throws Exception {
        when(invoiceService.getInvoice(1L)).thenReturn(invoiceResponseDto);

        mockMvc.perform(get("/api/v1/finance/invoices/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.invoiceId", is(1)));

        verify(invoiceService, times(1)).getInvoice(1L);
    }

    @Test
    @DisplayName("Should return 404 when invoice is not found")
    @WithMockUser(authorities = "FINANCE_OFFICER")
    void testGetInvoice_NotFound() throws Exception {
        when(invoiceService.getInvoice(999L)).thenThrow(new ResourceNotFoundException("Invoice not found"));

        mockMvc.perform(get("/api/v1/finance/invoices/999")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        verify(invoiceService, times(1)).getInvoice(999L);
    }

    @Test
    @DisplayName("Should get invoices by patient ID")
    @WithMockUser(authorities = "FINANCE_OFFICER")
    void testGetPatientInvoices() throws Exception {
        when(invoiceService.getPatientInvoices(10L)).thenReturn(Arrays.asList(invoiceResponseDto));

        mockMvc.perform(get("/api/v1/finance/invoices/patient/10")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        verify(invoiceService, times(1)).getPatientInvoices(10L);
    }

    @Test
    @DisplayName("Should update invoice status successfully")
    @WithMockUser(authorities = "FINANCE_OFFICER")
    void testUpdateInvoiceStatus() throws Exception {
        InvoiceResponseDto updatedDto = new InvoiceResponseDto(
                1L, 10L, "John Doe", 5L, "[]",
                100.0, 15.0, 115.0, LocalDateTime.now(), LocalDateTime.now().plusDays(30),
                InvoiceStatus.PAID
        );
        when(invoiceService.updateInvoiceStatus(1L, "PAID")).thenReturn(updatedDto);

        mockMvc.perform(patch("/api/v1/finance/invoices/1/status/PAID")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("PAID")));

        verify(invoiceService, times(1)).updateInvoiceStatus(1L, "PAID");
    }

    @Test
    @DisplayName("Should delete invoice successfully when authorized as ADMIN")
    @WithMockUser(authorities = "ADMIN")
    void testDeleteInvoice() throws Exception {
        doNothing().when(invoiceService).deleteInvoice(1L);

        mockMvc.perform(delete("/api/v1/finance/invoices/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(invoiceService, times(1)).deleteInvoice(1L);
    }

    @Test
    @DisplayName("Should return 403 Forbidden when unauthorized user tries to view invoices")
    @WithMockUser(authorities = "PATIENT")
    void testSecurity_AccessDenied() throws Exception {
        mockMvc.perform(get("/api/v1/finance/invoices")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verify(invoiceService, never()).getAllInvoices();
    }
}
