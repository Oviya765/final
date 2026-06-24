package com.HospitalManagement.controller;

import com.HospitalManagement.config.AuthenticationFilter;
import com.HospitalManagement.config.SecurityConfig;
import com.HospitalManagement.exception.GlobalExceptionHandler;
import com.HospitalManagement.exception.ResourceNotFoundException;
import com.HospitalManagement.requestdto.PaymentRequestDto;
import com.HospitalManagement.responsedto.PaymentResponseDto;
import com.HospitalManagement.service.JwtService;
import com.HospitalManagement.service.PaymentService;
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

@WebMvcTest(controllers = PaymentController.class)
@Import({SecurityConfig.class, AuthenticationFilter.class, GlobalExceptionHandler.class})
@DisplayName("Payment Controller Tests")
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentService paymentService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private AuthenticationProvider authenticationProvider;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private PaymentResponseDto paymentResponseDto;
    private PaymentRequestDto paymentRequestDto;

    @BeforeEach
    void setUp() {
        objectMapper.registerModule(new JavaTimeModule());
        paymentResponseDto = new PaymentResponseDto(
                1L, 5L, 10L, "John Doe", 50.0, "CASH", LocalDateTime.now(), "COMPLETED"
        );
        paymentRequestDto = new PaymentRequestDto(
                5L, 10L, 50.0, "CASH", LocalDateTime.now(), "COMPLETED"
        );
    }

    @Test
    @DisplayName("Should record manual payment successfully when authorized")
    @WithMockUser(authorities = "FINANCE_OFFICER")
    void testProcessPayment() throws Exception {
        when(paymentService.recordManualPayment(any(PaymentRequestDto.class))).thenReturn(paymentResponseDto);

        mockMvc.perform(post("/api/v1/finance/payments/manual")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(paymentRequestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentId", is(1)))
                .andExpect(jsonPath("$.patientName", is("John Doe")))
                .andExpect(jsonPath("$.amount", is(50.0)));

        verify(paymentService, times(1)).recordManualPayment(any(PaymentRequestDto.class));
    }

    @Test
    @DisplayName("Should return 400 when recording manual payment with 0 amount")
    @WithMockUser(authorities = "FINANCE_OFFICER")
    void testProcessPayment_InvalidAmount() throws Exception {
        PaymentRequestDto invalidRequest = new PaymentRequestDto(
                5L, 10L, 0.0, "CASH", LocalDateTime.now(), "COMPLETED"
        );

        mockMvc.perform(post("/api/v1/finance/payments/manual")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", is("Validation failed")));

        verify(paymentService, never()).recordManualPayment(any());
    }

    @Test
    @DisplayName("Should get all payments when authorized")
    @WithMockUser(authorities = "FINANCE_OFFICER")
    void testGetAllPayments() throws Exception {
        when(paymentService.getAllPayments()).thenReturn(Arrays.asList(paymentResponseDto));

        mockMvc.perform(get("/api/v1/finance/payments")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].paymentId", is(1)));

        verify(paymentService, times(1)).getAllPayments();
    }

    @Test
    @DisplayName("Should get payment by ID when authorized")
    @WithMockUser(authorities = "RECEPTION")
    void testGetPaymentById() throws Exception {
        when(paymentService.getPaymentById(1L)).thenReturn(paymentResponseDto);

        mockMvc.perform(get("/api/v1/finance/payments/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentId", is(1)));

        verify(paymentService, times(1)).getPaymentById(1L);
    }

    @Test
    @DisplayName("Should return 404 when payment is not found")
    @WithMockUser(authorities = "FINANCE_OFFICER")
    void testGetPaymentById_NotFound() throws Exception {
        when(paymentService.getPaymentById(999L)).thenThrow(new ResourceNotFoundException("Payment not found"));

        mockMvc.perform(get("/api/v1/finance/payments/999")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        verify(paymentService, times(1)).getPaymentById(999L);
    }

    @Test
    @DisplayName("Should get payments by invoice ID")
    @WithMockUser(authorities = "FINANCE_OFFICER")
    void testGetInvoicePayments() throws Exception {
        when(paymentService.getInvoicePayments(5L)).thenReturn(Arrays.asList(paymentResponseDto));

        mockMvc.perform(get("/api/v1/finance/payments/invoice/5")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        verify(paymentService, times(1)).getInvoicePayments(5L);
    }

    @Test
    @DisplayName("Should delete payment successfully when authorized as ADMIN")
    @WithMockUser(authorities = "ADMIN")
    void testDeletePayment() throws Exception {
        doNothing().when(paymentService).deletePayment(1L);

        mockMvc.perform(delete("/api/v1/finance/payments/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(paymentService, times(1)).deletePayment(1L);
    }

    @Test
    @DisplayName("Should return 403 Forbidden when unauthorized role accesses payments")
    @WithMockUser(authorities = "PATIENT")
    void testSecurity_AccessDenied() throws Exception {
        mockMvc.perform(get("/api/v1/finance/payments")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verify(paymentService, never()).getAllPayments();
    }
}
