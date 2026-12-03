package com.realestate.backend.service;

import com.realestate.backend.entity.User;
import com.realestate.backend.entity.enums.Role;
import com.realestate.backend.repository.AgencyProfileRepository;
import com.realestate.backend.repository.UserRepository;
import com.realestate.backend.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccountDeactivationTest {
    @Test
    void deactivationRevokesSessionsAndPreservesGoogleOnlyPasswordState() {
        var users = mock(UserRepository.class);
        var user = User.builder().id(1L).email("a@example.com").role(Role.CLIENT).googleSubject("google-id").isActive(true).build();
        when(users.findByEmailForUpdate(user.getEmail())).thenReturn(Optional.of(user));
        new UserService(users, mock(AgencyProfileRepository.class)).deactivateOwnAccount(user.getEmail());
        assertFalse(user.isActive());
        assertTrue(user.getVoluntarilyDeactivated());
        assertEquals(1, user.revision());
        assertFalse(user.hasUsablePassword());
    }

    @Test
    void signInDoesNotReactivateVoluntarilyDeactivatedAccount() {
        var users = mock(UserRepository.class);
        var user = User.builder().id(1L).email("a@example.com").role(Role.CLIENT).isActive(false).voluntarilyDeactivated(true).build();
        var auth = new AuthService(users, mock(AgencyProfileRepository.class), mock(PasswordEncoder.class), mock(JwtService.class));
        auth.signIn(user);
        assertFalse(user.isActive());
        assertTrue(user.getVoluntarilyDeactivated());
        verify(users, never()).save(user);
    }

    @Test
    void ownerCanExplicitlyReactivateOwnAccount() {
        var users = mock(UserRepository.class);
        var user = User.builder().id(1L).email("a@example.com").role(Role.CLIENT).isActive(false).voluntarilyDeactivated(true).build();
        when(users.findByEmailForUpdate(user.getEmail())).thenReturn(Optional.of(user));
        when(users.save(user)).thenReturn(user);
        new UserService(users, mock(AgencyProfileRepository.class)).reactivateOwnAccount(user.getEmail());
        assertTrue(user.isActive());
        assertFalse(user.getVoluntarilyDeactivated());
    }

    @Test
    void bannedAccountCannotUseSelfReactivation() {
        var users = mock(UserRepository.class);
        var user = User.builder().email("a@example.com").role(Role.CLIENT).isActive(false).voluntarilyDeactivated(false).build();
        when(users.findByEmailForUpdate(user.getEmail())).thenReturn(Optional.of(user));
        var service = new UserService(users, mock(AgencyProfileRepository.class));
        assertThrows(IllegalArgumentException.class, () -> service.reactivateOwnAccount(user.getEmail()));
    }

    @Test
    void bannedAccountCannotReactivateOnSignIn() {
        var user = User.builder().id(1L).email("a@example.com").role(Role.CLIENT).isActive(false).voluntarilyDeactivated(false).build();
        var auth = new AuthService(mock(UserRepository.class), mock(AgencyProfileRepository.class), mock(PasswordEncoder.class), mock(JwtService.class));
        assertThrows(IllegalArgumentException.class, () -> auth.signIn(user));
        assertFalse(user.isActive());
    }
}
