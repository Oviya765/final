package com.HospitalManagement.controller;

import com.HospitalManagement.config.AuthenticationFilter;
import com.HospitalManagement.config.SecurityConfig;
import com.HospitalManagement.entity.User;
import com.HospitalManagement.enums.Roles;
import com.HospitalManagement.exception.GlobalExceptionHandler;
import com.HospitalManagement.responsedto.NotificationResponseDto;
import com.HospitalManagement.service.AuthService;
import com.HospitalManagement.service.JwtService;
import com.HospitalManagement.service.NotificationService;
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

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = NotificationController.class)
@Import({SecurityConfig.class, AuthenticationFilter.class, GlobalExceptionHandler.class})
@DisplayName("Notification Controller Tests")
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NotificationService notificationService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private AuthenticationProvider authenticationProvider;

    private User currentUser;
    private NotificationResponseDto notificationResponseDto;

    @BeforeEach
    void setUp() {
        currentUser = User.builder()
                .userId(1L)
                .email("test@clinic.com")
                .role(Roles.PATIENT)
                .status("ACTIVE")
                .build();

        notificationResponseDto = new NotificationResponseDto(
                1L,
                1L,
                2L,
                "Patient John",
                "Appointment scheduled",
                "APPOINTMENT",
                "SMS",
                "INFO",
                "UNREAD",
                LocalDateTime.now(),
                null
        );

        when(authService.getAuthenticatedUser()).thenReturn(currentUser);
    }

    @Test
    @DisplayName("1. Should get user notifications successfully")
    @WithMockUser(username = "test@clinic.com")
    void testGetUserNotifications_Success() throws Exception {
        List<NotificationResponseDto> list = Arrays.asList(notificationResponseDto);
        when(notificationService.getUserNotifications(any(User.class))).thenReturn(list);

        mockMvc.perform(get("/api/v1/notifications")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].notificationId", is(1)))
                .andExpect(jsonPath("$[0].message", is("Appointment scheduled")));

        verify(notificationService, times(1)).getUserNotifications(any(User.class));
    }

    @Test
    @DisplayName("2. Should get unread count successfully")
    @WithMockUser(username = "test@clinic.com")
    void testGetUnreadCount_Success() throws Exception {
        when(notificationService.getUnreadCount(any(User.class))).thenReturn(5L);

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", is(5)));

        verify(notificationService, times(1)).getUnreadCount(any(User.class));
    }

    @Test
    @DisplayName("3. Should mark notification as read successfully")
    @WithMockUser(username = "test@clinic.com")
    void testMarkAsRead_Success() throws Exception {
        NotificationResponseDto readDto = new NotificationResponseDto(
                1L, 1L, 2L, "Patient John", "Appointment scheduled", "APPOINTMENT", "SMS", "INFO", "READ",
                LocalDateTime.now(), LocalDateTime.now()
        );
        when(notificationService.markAsRead(eq(1L), any(User.class))).thenReturn(readDto);

        mockMvc.perform(patch("/api/v1/notifications/1/read")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("READ")));

        verify(notificationService, times(1)).markAsRead(eq(1L), any(User.class));
    }

    @Test
    @DisplayName("4. Should mark all notifications as read successfully")
    @WithMockUser(username = "test@clinic.com")
    void testMarkAllAsRead_Success() throws Exception {
        doNothing().when(notificationService).markAllAsRead(any(User.class));

        mockMvc.perform(patch("/api/v1/notifications/read-all")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(notificationService, times(1)).markAllAsRead(any(User.class));
    }

    @Test
    @DisplayName("5. Should deny access to retrieve notifications if unauthorized")
    void testNotificationsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/notifications")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());

        verify(notificationService, never()).getUserNotifications(any(User.class));
    }
}
