package com.realestate.backend.service;

import com.realestate.backend.entity.*;
import com.realestate.backend.entity.enums.Role;
import com.realestate.backend.repository.*;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.stream.IntStream;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ListingLimitsTest {
    @Test void rejectsMoreThanFiveAgencyVerificationDocuments() {
        var users = mock(UserRepository.class);
        var encoder = mock(org.springframework.security.crypto.password.PasswordEncoder.class);
        var auth = new AuthService(users, mock(AgencyProfileRepository.class), encoder,
                mock(com.realestate.backend.security.JwtService.class));
        var request = com.realestate.backend.dto.RegisterRequest.builder()
                .email("agence@example.test").password("password").role("PROFESSIONAL")
                .documentUrls(IntStream.range(0, 6).mapToObj(i -> "doc" + i).toList()).build();
        assertThrows(IllegalArgumentException.class, () -> auth.register(request));
        verify(users, never()).save(any());
    }
    @Test void rejectsExcessPhotosAndClientPropertyDocuments() {
        var users = mock(UserRepository.class);
        var properties = mock(PropertyRepository.class);
        var residences = mock(ResidenceRepository.class);
        var user = User.builder().id(1L).role(Role.CLIENT).isIdentityVerified(true).build();
        when(users.findById(1L)).thenReturn(java.util.Optional.of(user));
        var propertyService = new PropertyService(properties, users, residences, mock(AgencyProfileRepository.class), mock(ReviewRepository.class));
        var residenceService = new ResidenceService(residences, users, mock(AgencyProfileRepository.class));
        var property = Property.builder().owner(user).images(IntStream.range(0, 11)
                .mapToObj(i -> PropertyImage.builder().imageUrl("image" + i).build()).toList()).build();
        var residence = Residence.builder().owner(user).images(IntStream.range(0, 11)
                .mapToObj(i -> ResidenceImage.builder().imageUrl("image" + i).build()).toList()).build();
        assertThrows(IllegalArgumentException.class, () -> propertyService.createProperty(property));
        assertThrows(IllegalArgumentException.class, () -> residenceService.createResidence(residence));
        property.setImages(new ArrayList<>());
        residence.setImages(new ArrayList<>());
        property.setDocuments(new ArrayList<>(IntStream.range(0, 6)
                .mapToObj(i -> PropertyDocument.builder().documentUrl("doc" + i).build()).toList()));
        residence.setDocuments(new ArrayList<>(IntStream.range(0, 6)
                .mapToObj(i -> ResidenceDocument.builder().documentUrl("doc" + i).build()).toList()));
        assertThrows(IllegalArgumentException.class, () -> propertyService.createProperty(property));
        assertThrows(IllegalArgumentException.class, () -> residenceService.createResidence(residence));
    }
}
