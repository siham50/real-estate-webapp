package com.realestate.backend.service;

import com.realestate.backend.entity.*;
import com.realestate.backend.entity.enums.VerificationStatus;
import com.realestate.backend.repository.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FavoriteServiceTest {
    @Test
    void listsOnlyVisibleFavoritesForAuthenticatedUser() {
        var favorites = mock(FavoriteRepository.class);
        var users = mock(UserRepository.class);
        var properties = mock(PropertyRepository.class);
        var user = User.builder().id(3L).email("client@example.com").build();
        var visible = Property.builder().id(1L).owner(user).isAvailable(true).verificationStatus(VerificationStatus.VERIFIED).build();
        var hidden = Property.builder().id(2L).owner(user).isAvailable(false).verificationStatus(VerificationStatus.VERIFIED).build();
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(favorites.findByUserIdOrderByIdDesc(3L)).thenReturn(List.of(Favorite.builder().property(visible).build(), Favorite.builder().property(hidden).build()));
        var service = new FavoriteService(favorites, users, properties);
        var result = service.list(user.getEmail());
        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getId());
    }

    @Test
    void hidesFavoritesOfDeactivatedOwners() {
        var favorites = mock(FavoriteRepository.class);
        var users = mock(UserRepository.class);
        var viewer = User.builder().id(3L).email("client@example.com").build();
        var owner = User.builder().id(4L).isActive(false).voluntarilyDeactivated(true).build();
        var property = Property.builder().id(1L).owner(owner).isAvailable(true).verificationStatus(VerificationStatus.VERIFIED).build();
        when(users.findByEmail(viewer.getEmail())).thenReturn(Optional.of(viewer));
        when(favorites.findByUserIdOrderByIdDesc(3L)).thenReturn(List.of(Favorite.builder().property(property).build()));
        var service = new FavoriteService(favorites, users, mock(PropertyRepository.class));
        assertTrue(service.list(viewer.getEmail()).isEmpty());
    }

    @Test
    void refusesUnavailableProperties() {
        var favorites = mock(FavoriteRepository.class);
        var users = mock(UserRepository.class);
        var properties = mock(PropertyRepository.class);
        when(users.findByEmail("client@example.com")).thenReturn(Optional.of(User.builder().id(3L).build()));
        when(properties.findById(2L)).thenReturn(Optional.of(Property.builder().isAvailable(false).build()));
        var service = new FavoriteService(favorites, users, properties);
        assertThrows(IllegalArgumentException.class, () -> service.add("client@example.com", 2L));
        verify(favorites, never()).save(any());
    }
}
