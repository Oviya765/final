package com.HospitalManagement.controller;

import com.HospitalManagement.config.AuthenticationFilter;
import com.HospitalManagement.config.SecurityConfig;
import com.HospitalManagement.enums.InventoryStatus;
import com.HospitalManagement.exception.BadRequestException;
import com.HospitalManagement.exception.GlobalExceptionHandler;
import com.HospitalManagement.exception.ResourceNotFoundException;
import com.HospitalManagement.requestdto.PharmacyRequestDto;
import com.HospitalManagement.responsedto.InventoryResponseDto;
import com.HospitalManagement.responsedto.StockSummaryResponseDto;
import com.HospitalManagement.service.InventoryService;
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

import java.time.LocalDate;
import java.util.Arrays;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = InventoryController.class)
@Import({SecurityConfig.class, AuthenticationFilter.class, GlobalExceptionHandler.class})
@DisplayName("Inventory Controller Tests")
class InventoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InventoryService inventoryService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private AuthenticationProvider authenticationProvider;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private InventoryResponseDto inventoryResponseDto;
    private PharmacyRequestDto pharmacyRequestDto;

    @BeforeEach
    void setUp() {
        objectMapper.registerModule(new JavaTimeModule());
        inventoryResponseDto = new InventoryResponseDto(
                1L, 2L, "MED-002", "Ibuprofen", "BATCH-123",
                100, "TABLET", LocalDate.of(2027, 12, 31), "Ais-B",
                1.50, InventoryStatus.IN_STOCK, false
        );
        pharmacyRequestDto = new PharmacyRequestDto(
                2L, "MED-002", "Ibuprofen", "Oral", "200mg", "ATC-002", false,
                "BATCH-123", 100, "TABLET", LocalDate.of(2027, 12, 31), "Ais-B",
                1.50, InventoryStatus.IN_STOCK, null, null, null, null, null, null
        );
    }

    @Test
    @DisplayName("Should get all inventory when authorized as PHARMACIST")
    @WithMockUser(authorities = "PHARMACIST")
    void testGetAllInventory() throws Exception {
        when(inventoryService.getAllInventory()).thenReturn(Arrays.asList(inventoryResponseDto));

        mockMvc.perform(get("/api/v1/pharmacist/inventory")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].inventoryId", is(1)))
                .andExpect(jsonPath("$[0].medicationName", is("Ibuprofen")));

        verify(inventoryService, times(1)).getAllInventory();
    }

    @Test
    @DisplayName("Should get inventory item by ID when authorized")
    @WithMockUser(authorities = "ADMIN")
    void testGetInventoryItemById() throws Exception {
        when(inventoryService.getInventoryItemById(1L)).thenReturn(inventoryResponseDto);

        mockMvc.perform(get("/api/v1/pharmacist/inventory/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inventoryId", is(1)))
                .andExpect(jsonPath("$.batchNumber", is("BATCH-123")));

        verify(inventoryService, times(1)).getInventoryItemById(1L);
    }

    @Test
    @DisplayName("Should return 404 when inventory item is not found")
    @WithMockUser(authorities = "PHARMACIST")
    void testGetInventoryItemById_NotFound() throws Exception {
        when(inventoryService.getInventoryItemById(999L)).thenThrow(new ResourceNotFoundException("Inventory item not found"));

        mockMvc.perform(get("/api/v1/pharmacist/inventory/999")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", is("Inventory item not found")));

        verify(inventoryService, times(1)).getInventoryItemById(999L);
    }

    @Test
    @DisplayName("Should get inventory by medication ID")
    @WithMockUser(authorities = "PHARMACIST")
    void testGetInventoryByMedication() throws Exception {
        when(inventoryService.getInventoryByMedication(2L)).thenReturn(Arrays.asList(inventoryResponseDto));

        mockMvc.perform(get("/api/v1/pharmacist/inventory/medication/2")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].medicationId", is(2)));

        verify(inventoryService, times(1)).getInventoryByMedication(2L);
    }

    @Test
    @DisplayName("Should get stock summary when authorized")
    @WithMockUser(authorities = "PHARMACIST")
    void testGetStockSummary() throws Exception {
        StockSummaryResponseDto summaryDto = new StockSummaryResponseDto(2L, "Ibuprofen", 100, "TABLET", 1);
        when(inventoryService.getStockSummary()).thenReturn(Arrays.asList(summaryDto));

        mockMvc.perform(get("/api/v1/pharmacist/inventory/summary")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].totalQuantity", is(100)));

        verify(inventoryService, times(1)).getStockSummary();
    }

    @Test
    @DisplayName("Should create inventory item successfully")
    @WithMockUser(authorities = "PHARMACIST")
    void testCreateInventoryItem() throws Exception {
        when(inventoryService.createInventoryItem(any(PharmacyRequestDto.class))).thenReturn(inventoryResponseDto);

        mockMvc.perform(post("/api/v1/pharmacist/inventory")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(pharmacyRequestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.inventoryId", is(1)))
                .andExpect(jsonPath("$.medicationName", is("Ibuprofen")));

        verify(inventoryService, times(1)).createInventoryItem(any(PharmacyRequestDto.class));
    }

    @Test
    @DisplayName("Should return 400 Bad Request when service throws BadRequestException")
    @WithMockUser(authorities = "PHARMACIST")
    void testCreateInventoryItem_BadRequest() throws Exception {
        when(inventoryService.createInventoryItem(any(PharmacyRequestDto.class)))
                .thenThrow(new BadRequestException("Medication ID is required"));

        mockMvc.perform(post("/api/v1/pharmacist/inventory")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(pharmacyRequestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", is("Medication ID is required")));

        verify(inventoryService, times(1)).createInventoryItem(any(PharmacyRequestDto.class));
    }

    @Test
    @DisplayName("Should update inventory item successfully")
    @WithMockUser(authorities = "ADMIN")
    void testUpdateInventoryItem() throws Exception {
        when(inventoryService.updateInventoryItem(eq(1L), any(PharmacyRequestDto.class))).thenReturn(inventoryResponseDto);

        mockMvc.perform(put("/api/v1/pharmacist/inventory/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(pharmacyRequestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inventoryId", is(1)));

        verify(inventoryService, times(1)).updateInventoryItem(eq(1L), any(PharmacyRequestDto.class));
    }

    @Test
    @DisplayName("Should delete inventory item successfully")
    @WithMockUser(authorities = "ADMIN")
    void testDeleteInventoryItem() throws Exception {
        doNothing().when(inventoryService).deleteInventoryItem(1L);

        mockMvc.perform(delete("/api/v1/pharmacist/inventory/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(inventoryService, times(1)).deleteInventoryItem(1L);
    }

    @Test
    @DisplayName("Should return 403 Forbidden when unauthorized role accesses inventory")
    @WithMockUser(authorities = "PATIENT")
    void testSecurity_AccessDenied() throws Exception {
        mockMvc.perform(get("/api/v1/pharmacist/inventory")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verify(inventoryService, never()).getAllInventory();
    }
}
