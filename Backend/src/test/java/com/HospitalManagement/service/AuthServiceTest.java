package com.HospitalManagement.service;

import com.HospitalManagement.entity.User;
import com.HospitalManagement.enums.Roles;
import com.HospitalManagement.repository.UserRepository;
import com.HospitalManagement.requestdto.AuthenticationRequest;
import com.HospitalManagement.requestdto.RegisterRequest;
import com.HospitalManagement.responsedto.AuthenticationResponse;
import com.HospitalManagement.responsedto.UserResponseDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Auth Service Tests")
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

    private User user;
    private RegisterRequest registerRequest;
    private AuthenticationRequest authRequest;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .userId(1L)
                .name("John Doe")
                .email("john.doe@example.com")
                .password("encodedPassword")
                .phone("1234567890")
                .role(Roles.PATIENT)
                .status("ACTIVE")
                .build();

        registerRequest = RegisterRequest.builder()
                .name("John Doe")
                .email("john.doe@example.com")
                .password("plainPassword")
                .phone("1234567890")
                .build();

        authRequest = AuthenticationRequest.builder()
                .email("john.doe@example.com")
                .password("plainPassword")
                .build();
    }

    @Test
    @DisplayName("Should register new user successfully")
    void testRegisterSuccess() {
        // Arrange
        when(userRepository.existsByEmail("john.doe@example.com")).thenReturn(false);
        when(passwordEncoder.encode("plainPassword")).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(user);

        // Act
        AuthenticationResponse result = authService.register(registerRequest);

        // Assert
        assertNotNull(result);
        assertEquals("User registered successfully", result.getMessage());
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    @DisplayName("Should throw exception when registering with duplicate email")
    void testRegisterDuplicateEmailThrowsException() {
        // Arrange
        when(userRepository.existsByEmail("john.doe@example.com")).thenReturn(true);

        // Act & Assert
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> authService.register(registerRequest));
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Should authenticate user and return token successfully")
    void testAuthenticateSuccess() {
        // Arrange
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(null); // success
        when(userRepository.findByEmail("john.doe@example.com")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(eq(user), anyBoolean())).thenReturn("jwt.token.value");

        // Act
        AuthenticationResponse result = authService.authenticate(authRequest);

        // Assert
        assertNotNull(result);
        assertEquals("jwt.token.value", result.getToken());
        assertEquals("User authenticated successfully", result.getMessage());
    }

    @Test
    @DisplayName("Should throw exception when authentication fails on bad credentials")
    void testAuthenticateBadCredentialsThrowsException() {
        // Arrange
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        // Act & Assert
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> authService.authenticate(authRequest));
        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        verify(userRepository, never()).findByEmail(anyString());
    }

    @Test
    @DisplayName("Should return authenticated user successfully")
    void testGetAuthenticatedUser() {
        // Arrange
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("john.doe@example.com");
        SecurityContextHolder.getContext().setAuthentication(authentication);

        when(userRepository.findByEmail("john.doe@example.com")).thenReturn(Optional.of(user));

        // Act
        User result = authService.getAuthenticatedUser();

        // Assert
        assertNotNull(result);
        assertEquals("john.doe@example.com", result.getEmail());
    }

    @Test
    @DisplayName("Should throw exception when authenticating and user is not found in database")
    void testAuthenticateUserNotFound() {
        // Arrange
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(null);
        when(userRepository.findByEmail("john.doe@example.com")).thenReturn(Optional.empty());

        // Act & Assert
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> authService.authenticate(authRequest));
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    @DisplayName("Should throw exception when authenticated user is not found in database")
    void testGetAuthenticatedUserNotFound() {
        // Arrange
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("john.doe@example.com");
        SecurityContextHolder.getContext().setAuthentication(authentication);

        when(userRepository.findByEmail("john.doe@example.com")).thenReturn(Optional.empty());

        // Act & Assert
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> authService.getAuthenticatedUser());
        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
    }

    @Test
    @DisplayName("Should change password successfully when password strength is valid")
    void testChangePasswordSuccess() {
        // Arrange
        when(userRepository.findByEmail("john.doe@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("StrongPass123!")).thenReturn("newEncodedPassword");
        when(jwtService.generateToken(eq(user), eq(false))).thenReturn("new.jwt.token");

        // Act
        AuthenticationResponse result = authService.changePassword("john.doe@example.com", "StrongPass123!");

        // Assert
        assertNotNull(result);
        assertEquals("new.jwt.token", result.getToken());
        assertEquals("Password changed successfully", result.getMessage());
        verify(userRepository, times(1)).save(user);
    }

    @Test
    @DisplayName("Should throw exception when changing password with weak password")
    void testChangePasswordInvalidStrength() {
        // Act & Assert
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> authService.changePassword("john.doe@example.com", "weak"));
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("at least 8 characters"));

        // Test default password block
        ResponseStatusException exceptionDefault = assertThrows(ResponseStatusException.class,
                () -> authService.changePassword("john.doe@example.com", "clinic@123"));
        assertEquals(HttpStatus.BAD_REQUEST, exceptionDefault.getStatusCode());
        assertTrue(exceptionDefault.getReason().contains("cannot be the default"));
    }

    @Test
    @DisplayName("Should get current user profile successfully")
    void testGetCurrentUserProfile() {
        // Arrange
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("john.doe@example.com");
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(userRepository.findByEmail("john.doe@example.com")).thenReturn(Optional.of(user));

        // Act
        UserResponseDto profile = authService.getCurrentUserProfile();

        // Assert
        assertNotNull(profile);
        assertEquals("John Doe", profile.name());
        assertEquals("john.doe@example.com", profile.email());
        assertEquals("PATIENT", profile.role());
    }
}
