package com.realestate.backend.controller;

import com.realestate.backend.entity.Property;
import com.realestate.backend.entity.Review;
import com.realestate.backend.entity.User;
import com.realestate.backend.entity.enums.Role;
import com.realestate.backend.entity.enums.VerificationStatus;
import com.realestate.backend.repository.*;
import com.realestate.backend.service.FileStorageService;
import org.junit.jupiter.api.Test;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PublicProfileControllerTest {
    @Test void bioIsSavedOnlyForTheAuthenticatedAccountAndHasALengthLimit() {
        var users = mock(UserRepository.class);
        var controller = new PublicProfileController(users, mock(AgencyProfileRepository.class), mock(PropertyRepository.class), mock(ResidenceRepository.class), mock(ReviewRepository.class), mock(FileStorageService.class));
        var user = User.builder().id(1L).email("owner@example.com").build();
        var authentication = mock(org.springframework.security.core.Authentication.class);
        when(authentication.getName()).thenReturn("owner@example.com");
        when(users.findByEmail("owner@example.com")).thenReturn(Optional.of(user));
        controller.updateBio(new PublicProfileController.BioRequest("  Bonjour  "), authentication);
        assertEquals("Bonjour", user.getBio());
        verify(users).findByEmail("owner@example.com");
        verify(users).save(user);
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> controller.updateBio(new PublicProfileController.BioRequest("x".repeat(1001)), authentication));
        verifyNoMoreInteractions(users);
    }

    @Test void clientBadgeRequiresAllThreeCriteria() {
        var users = mock(UserRepository.class);
        var agencies = mock(AgencyProfileRepository.class);
        var properties = mock(PropertyRepository.class);
        var residences = mock(ResidenceRepository.class);
        var reviews = mock(ReviewRepository.class);
        var controller = new PublicProfileController(users, agencies, properties, residences, reviews, mock(FileStorageService.class));
        var createdAt = java.time.LocalDateTime.of(2024, 8, 15, 12, 0);
        var user = User.builder().id(1L).firstName("A").lastName("B").role(Role.CLIENT).isActive(true).createdAt(createdAt).build();
        when(users.findById(1L)).thenReturn(Optional.of(user));
        when(agencies.findByUserId(1L)).thenReturn(Optional.empty());
        when(residences.findByOwnerIdAndIsDeletedFalse(1L)).thenReturn(List.of());
        var approved = Property.builder().verificationStatus(VerificationStatus.VERIFIED).build();
        var positive = Review.builder().rating(4).build();
        when(properties.findByOwnerIdAndIsDeletedFalse(1L)).thenReturn(Collections.nCopies(10, approved), Collections.nCopies(11, approved), Collections.nCopies(11, approved), Collections.nCopies(11, approved));
        when(reviews.findByTargetUserId(1L)).thenReturn(Collections.nCopies(5, positive), Collections.nCopies(4, positive), Collections.nCopies(5, Review.builder().rating(3).build()), Collections.nCopies(5, positive));
        assertFalse(controller.get(1L).verified());
        assertFalse(controller.get(1L).verified());
        assertFalse(controller.get(1L).verified());
        var verifiedProfile = controller.get(1L);
        assertTrue(verifiedProfile.verified());
        assertEquals(createdAt, verifiedProfile.createdAt());
    }
}
