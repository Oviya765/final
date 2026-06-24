package com.HospitalManagement.controller;

import com.HospitalManagement.config.AuthenticationFilter;
import com.HospitalManagement.config.SecurityConfig;
import com.HospitalManagement.entity.User;
import com.HospitalManagement.enums.LabOrderStatus;
import com.HospitalManagement.enums.LabResultFlag;
import com.HospitalManagement.enums.Roles;
import com.HospitalManagement.exception.GlobalExceptionHandler;
import com.HospitalManagement.exception.ResourceNotFoundException;
import com.HospitalManagement.requestdto.LabOrderRequestDto;
import com.HospitalManagement.requestdto.LabResultRequestDto;
import com.HospitalManagement.responsedto.LabOrderResponseDto;
import com.HospitalManagement.responsedto.LabResultResponseDto;
import com.HospitalManagement.service.*;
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
import java.util.Collections;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = LabController.class)
@Import({SecurityConfig.class, AuthenticationFilter.class, GlobalExceptionHandler.class})
@DisplayName("Lab Controller Tests")
class LabControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LabOrderService labOrderService;

    @MockitoBean
    private LabResultService labResultService;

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

    private User labTechUser;
    private User clinicianUser;
    private User adminUser;
    private LabOrderResponseDto labOrderResponseDto;
    private LabResultResponseDto labResultResponseDto;

    @BeforeEach
    void setUp() {
        objectMapper.registerModule(new JavaTimeModule());

        labTechUser = new User();
        labTechUser.setEmail("labtech@clinic.com");
        labTechUser.setRole(Roles.LAB_TECHNICIAN);

        clinicianUser = new User();
        clinicianUser.setEmail("clinician@clinic.com");
        clinicianUser.setRole(Roles.CLINICIAN);

        adminUser = new User();
        adminUser.setEmail("admin@clinic.com");
        adminUser.setRole(Roles.ADMIN);

        labOrderResponseDto = new LabOrderResponseDto(
                1L, 5L, 10L, "John Doe", 3L, "Dr. Smith",
                "[\"CBC\", \"Lipid\"]", "SAMPLE-101", LocalDateTime.now(),
                LabOrderStatus.ORDERED, null, Collections.emptyList()
        );

        labResultResponseDto = new LabResultResponseDto(
                1L, 1L, "CBC", "12.5", "g/dL", "{\"min\":12, \"max\":16}",
                LabResultFlag.NORMAL, LocalDateTime.now(), 2L, "Tech Jane"
        );
    }

    @Test
    @DisplayName("Should get all lab orders when authorized as LAB_TECHNICIAN")
    @WithMockUser(authorities = "LAB_TECHNICIAN")
    void testGetAllOrders() throws Exception {
        when(authService.getAuthenticatedUser()).thenReturn(labTechUser);
        when(labOrderService.getAllOrders()).thenReturn(Arrays.asList(labOrderResponseDto));

        mockMvc.perform(get("/api/v1/lab/orders")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].labOrderId", is(1)));

        verify(labOrderService, times(1)).getAllOrders();
    }

    @Test
    @DisplayName("Should get lab order by ID when authorized")
    @WithMockUser(authorities = "LAB_TECHNICIAN")
    void testGetOrderById() throws Exception {
        when(authService.getAuthenticatedUser()).thenReturn(labTechUser);
        when(labOrderService.getOrderById(1L)).thenReturn(labOrderResponseDto);

        mockMvc.perform(get("/api/v1/lab/orders/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.labOrderId", is(1)))
                .andExpect(jsonPath("$.patientName", is("John Doe")));

        verify(labOrderService, times(1)).getOrderById(1L);
    }

    @Test
    @DisplayName("Should return 404 when lab order is not found")
    @WithMockUser(authorities = "LAB_TECHNICIAN")
    void testGetOrderById_NotFound() throws Exception {
        when(authService.getAuthenticatedUser()).thenReturn(labTechUser);
        when(labOrderService.getOrderById(999L)).thenThrow(new ResourceNotFoundException("Lab order not found"));

        mockMvc.perform(get("/api/v1/lab/orders/999")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        verify(labOrderService, times(1)).getOrderById(999L);
    }

    @Test
    @DisplayName("Should create lab order successfully when authorized as CLINICIAN")
    @WithMockUser(authorities = "CLINICIAN")
    void testCreateOrder() throws Exception {
        LabOrderRequestDto requestDto = new LabOrderRequestDto(5L, "[\"CBC\"]", "SAMPLE-101", LocalDateTime.now());
        when(labOrderService.createOrder(any(LabOrderRequestDto.class))).thenReturn(labOrderResponseDto);

        mockMvc.perform(post("/api/v1/lab/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.labOrderId", is(1)));

        verify(labOrderService, times(1)).createOrder(any(LabOrderRequestDto.class));
    }

    @Test
    @DisplayName("Should return 400 when creating lab order with blank testsJson")
    @WithMockUser(authorities = "CLINICIAN")
    void testCreateOrder_InvalidData() throws Exception {
        LabOrderRequestDto requestDto = new LabOrderRequestDto(5L, "", "SAMPLE-101", LocalDateTime.now());

        mockMvc.perform(post("/api/v1/lab/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", is("Validation failed")));

        verify(labOrderService, never()).createOrder(any());
    }

    @Test
    @DisplayName("Should collect sample successfully when authorized as LAB_TECHNICIAN")
    @WithMockUser(authorities = "LAB_TECHNICIAN")
    void testCollectSample() throws Exception {
        LabOrderResponseDto updatedDto = new LabOrderResponseDto(
                1L, 5L, 10L, "John Doe", 3L, "Dr. Smith",
                "[\"CBC\"]", "SAMPLE-101", LocalDateTime.now(),
                LabOrderStatus.COLLECTED, null, Collections.emptyList()
        );
        when(labOrderService.collectSample(1L)).thenReturn(updatedDto);

        mockMvc.perform(patch("/api/v1/lab/orders/1/collect")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("COLLECTED")));

        verify(labOrderService, times(1)).collectSample(1L);
    }

    @Test
    @DisplayName("Should create lab result successfully when authorized as LAB_TECHNICIAN")
    @WithMockUser(authorities = "LAB_TECHNICIAN")
    void testCreateResult() throws Exception {
        LabResultRequestDto requestDto = new LabResultRequestDto(1L, "CBC", "12.5", "g/dL", "{\"min\":12}", LabResultFlag.NORMAL, LocalDateTime.now());
        when(labResultService.createResult(any(LabResultRequestDto.class))).thenReturn(labResultResponseDto);

        mockMvc.perform(post("/api/v1/lab/results")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resultId", is(1)))
                .andExpect(jsonPath("$.value", is("12.5")));

        verify(labResultService, times(1)).createResult(any(LabResultRequestDto.class));
    }

    @Test
    @DisplayName("Should delete lab result successfully when authorized as ADMIN")
    @WithMockUser(authorities = "ADMIN")
    void testDeleteResult() throws Exception {
        doNothing().when(labResultService).deleteResult(1L);

        mockMvc.perform(delete("/api/v1/lab/results/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(labResultService, times(1)).deleteResult(1L);
    }

    @Test
    @DisplayName("Should return 403 Forbidden when unauthorized role accesses results list")
    @WithMockUser(authorities = "PATIENT")
    void testSecurity_AccessDenied() throws Exception {
        mockMvc.perform(get("/api/v1/lab/results")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verify(labResultService, never()).getAllResults();
    }
}
