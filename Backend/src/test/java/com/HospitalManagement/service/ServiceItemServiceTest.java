package com.HospitalManagement.service;

import com.HospitalManagement.entity.ServiceItem;
import com.HospitalManagement.repository.ServiceItemRepository;
import com.HospitalManagement.responsedto.ServiceItemResponseDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Service Item Service Tests")
class ServiceItemServiceTest {

    @Mock
    private ServiceItemRepository serviceItemRepository;

    @InjectMocks
    private ServiceItemService serviceItemService;

    private ServiceItem serviceItem;

    @BeforeEach
    void setUp() {
        serviceItem = ServiceItem.builder()
                .serviceItemId(1L)
                .code("SRV-001")
                .name("General Consultation")
                .price(150.00)
                .department("OPD")
                .billingCategory("CONSULTATION")
                .status("ACTIVE")
                .build();
    }

    @Test
    @DisplayName("1. Should retrieve all service items successfully")
    void testGetAllServiceItems_Success() {
        // Arrange
        when(serviceItemRepository.findAll()).thenReturn(Arrays.asList(serviceItem));

        // Act
        List<ServiceItemResponseDto> result = serviceItemService.getAllServiceItems();

        // Assert
        assertNotNull(result);
        assertEquals(1, result.size());
        verify(serviceItemRepository, times(1)).findAll();
    }

    @Test
    @DisplayName("2. Should return empty list when no service items exist")
    void testGetAllServiceItems_EmptyResults() {
        // Arrange
        when(serviceItemRepository.findAll()).thenReturn(Collections.emptyList());

        // Act
        List<ServiceItemResponseDto> result = serviceItemService.getAllServiceItems();

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(serviceItemRepository, times(1)).findAll();
    }

    @Test
    @DisplayName("3. Should map ServiceItem entity fields to Response DTO correctly")
    void testGetAllServiceItems_DtoMapping() {
        // Arrange
        when(serviceItemRepository.findAll()).thenReturn(Arrays.asList(serviceItem));

        // Act
        List<ServiceItemResponseDto> result = serviceItemService.getAllServiceItems();

        // Assert
        assertNotNull(result);
        assertEquals(1, result.size());
        ServiceItemResponseDto dto = result.get(0);
        assertEquals(1L, dto.serviceItemId());
        assertEquals("SRV-001", dto.code());
        assertEquals("General Consultation", dto.name());
        assertEquals(150.00, dto.price());
        assertEquals("OPD", dto.department());
        assertEquals("CONSULTATION", dto.billingCategory());
        assertEquals("ACTIVE", dto.status());
        verify(serviceItemRepository, times(1)).findAll();
    }
}
