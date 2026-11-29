package com.realestate.backend.service;

import com.realestate.backend.entity.Property;
import com.realestate.backend.entity.Residence;
import com.realestate.backend.repository.*;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminResidenceTest {
    @Test
    void deletingResidencePreservesAndDetachesProperties() {
        var residences = mock(ResidenceRepository.class);
        var properties = mock(PropertyRepository.class);
        var residence = Residence.builder().id(7L).properties(new ArrayList<>()).build();
        var property = Property.builder().id(9L).residence(residence).build();
        residence.getProperties().add(property);
        when(residences.findById(7L)).thenReturn(Optional.of(residence));
        when(properties.findByResidenceId(7L)).thenReturn(List.of(property));
        var service = new AdminService(mock(UserRepository.class), properties, residences,
                mock(BookingRepository.class), mock(ReportRepository.class),
                mock(AgencyProfileRepository.class), mock(NotificationService.class), mock(ModerationActionRepository.class));

        service.hardDeleteResidence(7L);

        assertNull(property.getResidence());
        assertTrue(residence.getProperties().isEmpty());
        var order = inOrder(properties, residences);
        order.verify(properties).saveAllAndFlush(List.of(property));
        order.verify(residences).delete(residence);
        verify(properties, never()).delete(any());
    }
}
