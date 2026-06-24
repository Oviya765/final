package com.HospitalManagement.controller;

import com.HospitalManagement.config.AuthenticationFilter;
import com.HospitalManagement.config.SecurityConfig;
import com.HospitalManagement.exception.GlobalExceptionHandler;
import com.HospitalManagement.responsedto.ServiceItemResponseDto;
import com.HospitalManagement.service.JwtService;
import com.HospitalManagement.service.ServiceItemService;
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

import java.util.Arrays;
import java.util.Collections;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ServiceItemController.class)
@Import({SecurityConfig.class, AuthenticationFilter.class, GlobalExceptionHandler.class})
@DisplayName("Service Item Controller Tests")
class ServiceItemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ServiceItemService serviceItemService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private AuthenticationProvider authenticationProvider;

    @Test
    @DisplayName("1. Should get all service items successfully for finance officer")
    @WithMockUser(authorities = "FINANCE_OFFICER")
    void testGetAllServiceItems_Success() throws Exception {
        ServiceItemResponseDto item = new ServiceItemResponseDto(
                1L,
                "SRV001",
                "Blood Test",
                50.0,
                "LAB",
                "DIAGNOSTICS",
                "ACTIVE"
        );
        when(serviceItemService.getAllServiceItems()).thenReturn(Arrays.asList(item));

        mockMvc.perform(get("/api/v1/finance/service-items")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].serviceItemId", is(1)))
                .andExpect(jsonPath("$[0].name", is("Blood Test")));

        verify(serviceItemService, times(1)).getAllServiceItems();
    }

    @Test
    @DisplayName("2. Should get empty list of service items successfully for admin")
    @WithMockUser(authorities = "ADMIN")
    void testGetAllServiceItems_Empty() throws Exception {
        when(serviceItemService.getAllServiceItems()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/v1/finance/service-items")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        verify(serviceItemService, times(1)).getAllServiceItems();
    }

    @Test
    @DisplayName("3. Should deny access to get service items for patient")
    @WithMockUser(authorities = "PATIENT")
    void testGetAllServiceItems_Forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/finance/service-items")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verify(serviceItemService, never()).getAllServiceItems();
    }
}
