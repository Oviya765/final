package com.HospitalManagement.controller;

import com.HospitalManagement.config.AuthenticationFilter;
import com.HospitalManagement.config.SecurityConfig;
import com.HospitalManagement.enums.EncounterStatus;
import com.HospitalManagement.exception.GlobalExceptionHandler;
import com.HospitalManagement.requestdto.EncounterRequestDto;
import com.HospitalManagement.responsedto.EncounterResponseDto;
import com.HospitalManagement.service.EncounterService;
import com.HospitalManagement.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = EncounterController.class)
@Import({SecurityConfig.class, AuthenticationFilter.class, GlobalExceptionHandler.class})
@DisplayName("Encounter Controller Tests")
class EncounterControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EncounterService encounterService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private AuthenticationProvider authenticationProvider;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private EncounterRequestDto encounterRequestDto;
    private EncounterResponseDto encounterResponseDto;
    private LocalDateTime now;

    @BeforeEach
    void setUp() {
	now = LocalDateTime.now();

	encounterRequestDto = new EncounterRequestDto(
		1L,
		"Routine Checkup",
		"Patient complaining of headache",
		"{\"temp\": 37.5}",
		"{\"notes\": \"Patient seems fine\"}",
		"{\"diagnosis\": \"Common Cold\"}",
		"{\"orders\": []}",
		null,
		EncounterStatus.IN_PROGRESS
	);

	encounterResponseDto = new EncounterResponseDto(
		1L,
		1L,
		"John Doe",
		1L,
		"Dr. Smith",
		"Routine Checkup",
		"Patient complaining of headache",
		"{\"temp\": 37.5}",
		"{\"notes\": \"Patient seems fine\"}",
		"{\"diagnosis\": \"Common Cold\"}",
		"{\"orders\": []}",
		now,
		null,
		EncounterStatus.IN_PROGRESS,
		null,
		null,
		null,
		null
	);
    }

    @Test
    @DisplayName("Should get all encounters")
    @WithMockUser(authorities = "CLINICIAN")
    void testGetAllEncounters() throws Exception {
	List<EncounterResponseDto> encounters = Arrays.asList(encounterResponseDto);
	when(encounterService.getAllEncounters()).thenReturn(encounters);

	mockMvc.perform(get("/api/v1/clinician/encounters")
		.contentType(MediaType.APPLICATION_JSON))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$", hasSize(1)))
		.andExpect(jsonPath("$[0].encounterId", is(1)))
		.andExpect(jsonPath("$[0].visitType", is("Routine Checkup")))
		.andExpect(jsonPath("$[0].status", is("IN_PROGRESS")));

	verify(encounterService, times(1)).getAllEncounters();
    }

    @Test
    @DisplayName("Should get encounter by ID")
    @WithMockUser(authorities = "CLINICIAN")
    void testGetEncounterById() throws Exception {
	when(encounterService.getEncounterById(1L)).thenReturn(encounterResponseDto);

	mockMvc.perform(get("/api/v1/clinician/encounters/1")
		.contentType(MediaType.APPLICATION_JSON))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.encounterId", is(1)))
		.andExpect(jsonPath("$.patientName", is("John Doe")))
		.andExpect(jsonPath("$.chiefComplaint", is("Patient complaining of headache")))
		.andExpect(jsonPath("$.visitType", is("Routine Checkup")));

	verify(encounterService, times(1)).getEncounterById(1L);
    }

    @Test
    @DisplayName("Should create encounter successfully")
    @WithMockUser(authorities = "CLINICIAN")
    void testCreateEncounter() throws Exception {
	when(encounterService.createEncounter(org.mockito.ArgumentMatchers.any(EncounterRequestDto.class)))
		.thenReturn(encounterResponseDto);

	mockMvc.perform(post("/api/v1/clinician/encounters")
		.contentType(MediaType.APPLICATION_JSON)
		.content(objectMapper.writeValueAsString(encounterRequestDto)))
		.andExpect(status().isCreated())
		.andExpect(jsonPath("$.encounterId", is(1)))
		.andExpect(jsonPath("$.status", is("IN_PROGRESS")))
		.andExpect(jsonPath("$.clinicianName", is("Dr. Smith")));

	verify(encounterService, times(1)).createEncounter(org.mockito.ArgumentMatchers.any(EncounterRequestDto.class));
    }

    @Test
    @DisplayName("Should update encounter successfully")
    @WithMockUser(authorities = "CLINICIAN")
    void testUpdateEncounter() throws Exception {
	EncounterRequestDto updateDto = new EncounterRequestDto(
		1L, "Follow-up Visit", "Patient recovery check",
		"{\"temp\": 37.0}", "{\"notes\": \"Patient recovering well\"}",
		"{\"diagnosis\": \"Common Cold - Recovering\"}", "{\"orders\": []}", null,
		EncounterStatus.IN_PROGRESS
	);

	EncounterResponseDto updatedResponse = new EncounterResponseDto(
		1L, 1L, "John Doe", 1L, "Dr. Smith", "Follow-up Visit",
		"Patient recovery check", "{\"temp\": 37.0}", "{\"notes\": \"Patient recovering well\"}",
		"{\"diagnosis\": \"Common Cold - Recovering\"}", "{\"orders\": []}",
		now, null, EncounterStatus.IN_PROGRESS, null, null, null, null
	);

	when(encounterService.updateEncounter(1L, updateDto)).thenReturn(updatedResponse);

	mockMvc.perform(put("/api/v1/clinician/encounters/1")
		.contentType(MediaType.APPLICATION_JSON)
		.content(objectMapper.writeValueAsString(updateDto)))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.visitType", is("Follow-up Visit")))
		.andExpect(jsonPath("$.chiefComplaint", is("Patient recovery check")));

	verify(encounterService, times(1)).updateEncounter(1L, updateDto);
    }

    @Test
    @DisplayName("Should complete encounter successfully")
    @WithMockUser(authorities = "CLINICIAN")
    void testCompleteEncounter() throws Exception {
	EncounterRequestDto completeDto = new EncounterRequestDto(
		1L, "Routine Checkup", "Patient complaining of headache",
		"{\"temp\": 37.5}", "{\"notes\": \"Patient seems fine\"}",
		"{\"diagnosis\": \"Common Cold\"}", "{\"orders\": []}", null,
		EncounterStatus.COMPLETED
	);

	LocalDateTime endTime = now.plusHours(1);
	EncounterResponseDto completedResponse = new EncounterResponseDto(
		1L, 1L, "John Doe", 1L, "Dr. Smith", "Routine Checkup",
		"Patient complaining of headache", "{\"temp\": 37.5}", "{\"notes\": \"Patient seems fine\"}",
		"{\"diagnosis\": \"Common Cold\"}", "{\"orders\": []}",
		now, endTime, EncounterStatus.COMPLETED, null, 1L, "Dr. Smith", endTime
	);

	when(encounterService.updateEncounter(1L, completeDto)).thenReturn(completedResponse);

	mockMvc.perform(put("/api/v1/clinician/encounters/1")
		.contentType(MediaType.APPLICATION_JSON)
		.content(objectMapper.writeValueAsString(completeDto)))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.status", is("COMPLETED")))
		.andExpect(jsonPath("$.signedByName", is("Dr. Smith")));

	verify(encounterService, times(1)).updateEncounter(1L, completeDto);
    }

    @Test
    @DisplayName("Should delete encounter")
    @WithMockUser(authorities = "CLINICIAN")
    void testDeleteEncounter() throws Exception {
	doNothing().when(encounterService).deleteEncounter(1L);

	mockMvc.perform(delete("/api/v1/clinician/encounters/1")
		.contentType(MediaType.APPLICATION_JSON))
		.andExpect(status().isNoContent());

	verify(encounterService, times(1)).deleteEncounter(1L);
    }

    @Test
    @DisplayName("Should map service runtime error to a 400 response")
    @WithMockUser(authorities = "CLINICIAN")
    void testGetEncounterNotFound() throws Exception {
	when(encounterService.getEncounterById(999L))
		.thenThrow(new RuntimeException("Encounter not found"));

	mockMvc.perform(get("/api/v1/clinician/encounters/999")
		.contentType(MediaType.APPLICATION_JSON))
		.andExpect(status().isBadRequest());

	verify(encounterService, times(1)).getEncounterById(999L);
    }

    @Test
    @DisplayName("Should handle invalid encounter request with bad data")
    @WithMockUser(authorities = "CLINICIAN")
    void testCreateEncounterWithInvalidData() throws Exception {
	String invalidJson = "{\"patientId\": -1}";

	mockMvc.perform(post("/api/v1/clinician/encounters")
		.contentType(MediaType.APPLICATION_JSON)
		.content(invalidJson))
		.andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return encounters with vitals and notes as JSON")
    @WithMockUser(authorities = "CLINICIAN")
    void testGetEncounterWithJsonData() throws Exception {
	when(encounterService.getEncounterById(1L)).thenReturn(encounterResponseDto);

	mockMvc.perform(get("/api/v1/clinician/encounters/1")
		.contentType(MediaType.APPLICATION_JSON))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.vitalsJson", notNullValue()))
		.andExpect(jsonPath("$.notesJson", notNullValue()))
		.andExpect(jsonPath("$.diagnosesJson", notNullValue()));

	verify(encounterService, times(1)).getEncounterById(1L);
    }
}
