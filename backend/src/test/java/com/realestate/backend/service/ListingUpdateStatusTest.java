package com.realestate.backend.service;

import com.realestate.backend.entity.Property;
import com.realestate.backend.entity.Residence;
import com.realestate.backend.entity.enums.VerificationStatus;
import com.realestate.backend.repository.*;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ListingUpdateStatusTest {
    @Test void editingPreservesPublicationAndModerationStatus() {
        var properties = mock(PropertyRepository.class);
        var residences = mock(ResidenceRepository.class);
        var property = Property.builder().id(1L).verificationStatus(VerificationStatus.VERIFIED).isAvailable(true).build();
        var residence = Residence.builder().id(2L).verificationStatus(VerificationStatus.VERIFIED).isAvailable(false).build();
        when(properties.findById(1L)).thenReturn(Optional.of(property));
        when(properties.save(property)).thenReturn(property);
        when(residences.findById(2L)).thenReturn(Optional.of(residence));
        when(residences.save(residence)).thenReturn(residence);
        var propertyService = new PropertyService(properties, mock(UserRepository.class), residences, mock(AgencyProfileRepository.class), mock(ReviewRepository.class));
        var residenceService = new ResidenceService(residences, mock(UserRepository.class), mock(AgencyProfileRepository.class));
        propertyService.updateProperty(1L, Property.builder().title("Nouveau titre").build());
        residenceService.updateResidence(2L, Residence.builder().name("Nouveau nom").build());
        assertEquals(VerificationStatus.VERIFIED, property.getVerificationStatus());
        assertTrue(property.isAvailable());
        assertEquals(VerificationStatus.VERIFIED, residence.getVerificationStatus());
        assertFalse(residence.isAvailable());
    }
}
