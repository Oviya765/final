package com.HospitalManagement.controller;

import com.HospitalManagement.config.AuthenticationFilter;
import com.HospitalManagement.config.SecurityConfig;
import com.HospitalManagement.exception.GlobalExceptionHandler;
import com.HospitalManagement.requestdto.AuthenticationRequest;
import com.HospitalManagement.requestdto.ChangePasswordRequest;
import com.HospitalManagement.requestdto.RegisterRequest;
import com.HospitalManagement.responsedto.AuthenticationResponse;
import com.HospitalManagement.responsedto.UserResponseDto;
import com.HospitalManagement.service.AuthService;
import com.HospitalManagement.service.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = AuthController.class)
@Import({SecurityConfig.class, AuthenticationFilter.class, GlobalExceptionHandler.class})
@DisplayName("Auth Controller Tests")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private AuthenticationProvider authenticationProvider;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private RegisterRequest registerRequest;
    private AuthenticationRequest authenticationRequest;
    private AuthenticationResponse authenticationResponse;
    private UserResponseDto userResponseDto;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest("Test User", "test@clinic.com", "clinic@123", "1234567890");
        authenticationRequest = new AuthenticationRequest("test@clinic.com", "clinic@123");
        authenticationResponse = new AuthenticationResponse("mock-jwt-token", "Success");
        userResponseDto = new UserResponseDto(
                1L,
                "Test User",
                "test@clinic.com",
                "1234567890",
                "PATIENT",
                "ACTIVE",
                LocalDateTime.now(),
                LocalDateTime.now()
        );
    }

    @Test
    @DisplayName("1. Should register user successfully")
    void testRegister_Success() throws Exception {
        when(authService.register(any(RegisterRequest.class))).thenReturn(authenticationResponse);

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", is("mock-jwt-token")))
                .andExpect(jsonPath("$.message", is("Success")));

        verify(authService, times(1)).register(any(RegisterRequest.class));
    }

    @Test
    @DisplayName("2. Should authenticate user successfully")
    void testAuthenticate_Success() throws Exception {
        when(authService.authenticate(any(AuthenticationRequest.class))).thenReturn(authenticationResponse);

        mockMvc.perform(post("/api/v1/auth/authenticate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(authenticationRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", is("mock-jwt-token")));

        verify(authService, times(1)).authenticate(any(AuthenticationRequest.class));
    }

    @Test
    @DisplayName("3. Should return unauthorized when authentication fails")
    void testAuthenticate_Failure() throws Exception {
        when(authService.authenticate(any(AuthenticationRequest.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        mockMvc.perform(post("/api/v1/auth/authenticate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(authenticationRequest)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("Invalid email or password")));

        verify(authService, times(1)).authenticate(any(AuthenticationRequest.class));
    }

    @Test
    @DisplayName("4. Should change password successfully when authenticated")
    @WithMockUser(username = "test@clinic.com")
    void testChangePassword_Success() throws Exception {
        ChangePasswordRequest changeRequest = new ChangePasswordRequest("newSecurePassword123!");
        when(authService.changePassword(eq("test@clinic.com"), eq("newSecurePassword123!")))
                .thenReturn(new AuthenticationResponse("new-token", "Password changed successfully"));

        mockMvc.perform(put("/api/v1/auth/change-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(changeRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", is("new-token")))
                .andExpect(jsonPath("$.message", is("Password changed successfully")));

        verify(authService, times(1)).changePassword(eq("test@clinic.com"), eq("newSecurePassword123!"));
    }

    @Test
    @DisplayName("5. Should get current user profile successfully")
    @WithMockUser(username = "test@clinic.com")
    void testGetCurrentUserProfile_Success() throws Exception {
        when(authService.getCurrentUserProfile()).thenReturn(userResponseDto);

        mockMvc.perform(get("/api/v1/auth/me")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId", is(1)))
                .andExpect(jsonPath("$.email", is("test@clinic.com")));

        verify(authService, times(1)).getCurrentUserProfile();
    }
}
