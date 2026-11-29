package com.realestate.backend.service;

import com.realestate.backend.entity.Property;
import com.realestate.backend.entity.User;
import com.realestate.backend.repository.PropertyRepository;
import com.realestate.backend.repository.ResidenceRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ArchiveServiceTest {
    @Test void onlyOwnerCanArchiveAndRestore() {
        var properties = mock(PropertyRepository.class);
        var item = Property.builder().id(7L).owner(User.builder().email("owner@example.com").build()).build();
        when(properties.findById(7L)).thenReturn(Optional.of(item));
        when(properties.save(item)).thenReturn(item);
        var service = new ArchiveService(properties, mock(ResidenceRepository.class));
        assertThrows(AccessDeniedException.class, () -> service.property(7L, true, "other@example.com"));
        assertFalse(item.isArchived());
        assertTrue(service.property(7L, true, "owner@example.com").isArchived());
        assertFalse(service.property(7L, false, "owner@example.com").isArchived());
    }
}
