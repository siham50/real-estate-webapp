package com.realestate.backend.security;

import com.realestate.backend.entity.User;
import com.realestate.backend.entity.enums.Role;
import com.realestate.backend.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class VoluntaryDeactivationAuthenticationTest {
    @AfterEach void clearContext() { SecurityContextHolder.clearContext(); }

    @Test void voluntarilyDeactivatedUserWithValidTokenCanAccessProfile() throws Exception {
        var jwt = mock(JwtService.class);
        var users = mock(UserRepository.class);
        var user = User.builder().id(7L).email("user@example.com").password("hash").role(Role.CLIENT).isActive(false).voluntarilyDeactivated(true).build();
        when(jwt.extractUsername("token")).thenReturn(user.getEmail());
        when(jwt.isTokenValid("token", user.getEmail(), user.revision())).thenReturn(true);
        when(jwt.belongsToUser(eq("token"), eq(user.getId()), any())).thenReturn(true);
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        var request = new MockHttpServletRequest("GET", "/api/users/7/profile");
        request.addHeader("Authorization", "Bearer token");
        var response = new MockHttpServletResponse();
        new JwtAuthenticationFilter(jwt, users).doFilter(request, response, new MockFilterChain());
        assertEquals(user.getEmail(), SecurityContextHolder.getContext().getAuthentication().getName());
        assertFalse(user.isActive());
    }

    @Test void bannedUserCannotAuthenticate() throws Exception {
        var jwt = mock(JwtService.class);
        var users = mock(UserRepository.class);
        var user = User.builder().id(7L).email("user@example.com").password("hash").role(Role.CLIENT).isActive(false).voluntarilyDeactivated(false).build();
        when(jwt.extractUsername("token")).thenReturn(user.getEmail());
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        var request = new MockHttpServletRequest("GET", "/api/users/7/profile");
        request.addHeader("Authorization", "Bearer token");
        new JwtAuthenticationFilter(jwt, users).doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
