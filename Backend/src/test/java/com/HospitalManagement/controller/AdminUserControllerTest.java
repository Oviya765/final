package com.HospitalManagement.controller;

import com.HospitalManagement.config.AuthenticationFilter;
import com.HospitalManagement.config.SecurityConfig;
import com.HospitalManagement.exception.GlobalExceptionHandler;
import com.HospitalManagement.exception.ResourceNotFoundException;
import com.HospitalManagement.requestdto.AdminCreateUserRequestDto;
import com.HospitalManagement.requestdto.AdminUpdateUserRequestDto;
import com.HospitalManagement.responsedto.UserResponseDto;
import com.HospitalManagement.service.AdminUserService;
import com.HospitalManagement.service.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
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

@WebMvcTest(controllers = AdminUserController.class)
@Import({SecurityConfig.class, AuthenticationFilter.class, GlobalExceptionHandler.class})
@DisplayName("AdminUser Controller Tests")
class AdminUserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminUserService adminUserService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private AuthenticationProvider authenticationProvider;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Should get all users when authorized as ADMIN")
    @WithMockUser(authorities = "ADMIN")
    void testGetAllUsers() throws Exception {
        UserResponseDto userDto = new UserResponseDto(1L, "Admin User", "admin@hospital.com", "1234567890", "ADMIN", "ACTIVE", LocalDateTime.now(), LocalDateTime.now());
        when(adminUserService.getAllUsers()).thenReturn(Arrays.asList(userDto));

        mockMvc.perform(get("/api/v1/admin/users")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].userId", is(1)))
                .andExpect(jsonPath("$[0].name", is("Admin User")))
                .andExpect(jsonPath("$[0].email", is("admin@hospital.com")));

        verify(adminUserService, times(1)).getAllUsers();
    }

    @Test
    @DisplayName("Should get user by ID when authorized as ADMIN")
    @WithMockUser(authorities = "ADMIN")
    void testGetUserById() throws Exception {
        UserResponseDto userDto = new UserResponseDto(1L, "Admin User", "admin@hospital.com", "1234567890", "ADMIN", "ACTIVE", LocalDateTime.now(), LocalDateTime.now());
        when(adminUserService.getUserById(1L)).thenReturn(userDto);

        mockMvc.perform(get("/api/v1/admin/users/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId", is(1)))
                .andExpect(jsonPath("$.name", is("Admin User")))
                .andExpect(jsonPath("$.email", is("admin@hospital.com")));

        verify(adminUserService, times(1)).getUserById(1L);
    }

    @Test
    @DisplayName("Should return 404 when user is not found")
    @WithMockUser(authorities = "ADMIN")
    void testGetUserById_NotFound() throws Exception {
        when(adminUserService.getUserById(999L)).thenThrow(new ResourceNotFoundException("User not found with id 999"));

        mockMvc.perform(get("/api/v1/admin/users/999")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", is("User not found with id 999")));

        verify(adminUserService, times(1)).getUserById(999L);
    }

    @Test
    @DisplayName("Should create user successfully when authorized as ADMIN")
    @WithMockUser(authorities = "ADMIN")
    void testCreateUser() throws Exception {
        AdminCreateUserRequestDto requestDto = new AdminCreateUserRequestDto("John Doe", "john@hospital.com", "password123", "9876543210", "CLINICIAN", "ACTIVE");
        UserResponseDto responseDto = new UserResponseDto(2L, "John Doe", "john@hospital.com", "9876543210", "CLINICIAN", "ACTIVE", LocalDateTime.now(), LocalDateTime.now());
        when(adminUserService.createUser(any(AdminCreateUserRequestDto.class))).thenReturn(responseDto);

        mockMvc.perform(post("/api/v1/admin/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId", is(2)))
                .andExpect(jsonPath("$.name", is("John Doe")))
                .andExpect(jsonPath("$.role", is("CLINICIAN")));

        verify(adminUserService, times(1)).createUser(any(AdminCreateUserRequestDto.class));
    }

    @Test
    @DisplayName("Should return 400 when creating user with invalid email")
    @WithMockUser(authorities = "ADMIN")
    void testCreateUser_InvalidEmail() throws Exception {
        AdminCreateUserRequestDto requestDto = new AdminCreateUserRequestDto("John Doe", "invalid-email", "password123", "9876543210", "CLINICIAN", "ACTIVE");

        mockMvc.perform(post("/api/v1/admin/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", is("Validation failed")));

        verify(adminUserService, never()).createUser(any());
    }

    @Test
    @DisplayName("Should update user successfully when authorized as ADMIN")
    @WithMockUser(authorities = "ADMIN")
    void testUpdateUser() throws Exception {
        AdminUpdateUserRequestDto requestDto = new AdminUpdateUserRequestDto("John Updated", "john@hospital.com", "newpassword123", "9876543210", "CLINICIAN", "ACTIVE");
        UserResponseDto responseDto = new UserResponseDto(2L, "John Updated", "john@hospital.com", "9876543210", "CLINICIAN", "ACTIVE", LocalDateTime.now(), LocalDateTime.now());
        when(adminUserService.updateUser(eq(2L), any(AdminUpdateUserRequestDto.class))).thenReturn(responseDto);

        mockMvc.perform(put("/api/v1/admin/users/2")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId", is(2)))
                .andExpect(jsonPath("$.name", is("John Updated")));

        verify(adminUserService, times(1)).updateUser(eq(2L), any(AdminUpdateUserRequestDto.class));
    }

    @Test
    @DisplayName("Should deactivate user successfully when authorized as ADMIN")
    @WithMockUser(authorities = "ADMIN")
    void testDeactivateUser() throws Exception {
        doNothing().when(adminUserService).deactivateUser(1L);

        mockMvc.perform(delete("/api/v1/admin/users/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(adminUserService, times(1)).deactivateUser(1L);
    }

    @Test
    @DisplayName("Should return 403 Forbidden when unauthorized user tries to access endpoints")
    @WithMockUser(authorities = "PATIENT")
    void testSecurity_AccessDenied() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verify(adminUserService, never()).getAllUsers();
    }
}
