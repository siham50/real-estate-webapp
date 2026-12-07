package com.realestate.backend.controller;

import com.realestate.backend.entity.*;
import com.realestate.backend.repository.*;
import com.realestate.backend.service.FileStorageService;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MyDocumentsControllerTest {
    @Test void listsOnlyCurrentUsersDocumentsAndDeduplicatesLegacyUrl() {
        var users = mock(UserRepository.class);
        var agencies = mock(AgencyProfileRepository.class);
        var properties = mock(PropertyRepository.class);
        var residences = mock(ResidenceRepository.class);
        var storage = mock(FileStorageService.class);
        var controller = new MyDocumentsController(users, agencies, properties, residences, storage);
        var auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("owner@example.com");
        when(users.findByEmailIgnoreCase("owner@example.com")).thenReturn(Optional.of(User.builder().id(1L).identityDocumentUrl("/uploads/id.pdf").build()));
        when(agencies.findByUserId(1L)).thenReturn(Optional.empty());
        var doc = PropertyDocument.builder().documentUrl("/uploads/deed.pdf").build();
        when(properties.findByOwnerIdAndIsDeletedFalse(1L)).thenReturn(List.of(Property.builder().id(12L).title("Maison").documentUrl("/uploads/deed.pdf").documents(List.of(doc)).build()));
        when(residences.findByOwnerIdAndIsDeletedFalse(1L)).thenReturn(List.of());

        var groups = controller.list(auth);
        assertEquals(2, groups.size());
        assertEquals(1, groups.get(1).count());
        assertThrows(ResponseStatusException.class, () -> controller.view(auth, "property", 99, 0));
        assertThrows(ResponseStatusException.class, () -> controller.view(auth, "property", 12, 2));
        verifyNoInteractions(storage);
    }
}
