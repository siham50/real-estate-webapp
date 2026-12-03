package com.realestate.backend.controller;

import com.realestate.backend.dto.UpdateProfileDTO;

import org.springframework.security.core.Authentication;
import com.realestate.backend.dto.UserDTO;
import com.realestate.backend.entity.User;
import com.realestate.backend.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final com.realestate.backend.service.AccountRemovalService accountRemovalService;

    public record IdentityDocuments(List<String> urls) {}

    @PostMapping("/me/reactivate")
    public ResponseEntity<?> reactivateOwnAccount(Authentication authentication) {
        try {
            return ResponseEntity.ok(userService.reactivateOwnAccount(authentication.getName()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/me/delete-account")
    public ResponseEntity<?> deleteOwnAccount(Authentication authentication) {
        try {
            accountRemovalService.remove(authentication.getName());
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/me/deactivate")
    public ResponseEntity<?> deactivateOwnAccount(Authentication authentication) {
        try {
            userService.deactivateOwnAccount(authentication.getName());
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PutMapping("/{id}/identity-documents")
    public ResponseEntity<?> updateIdentityDocuments(@PathVariable Long id, @RequestBody IdentityDocuments body, Authentication authentication) {
        try {
            return ResponseEntity.ok(userService.updateIdentityDocuments(id, authentication.getName(), body.urls()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping
    public ResponseEntity<List<UserDTO>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserDTO> getUserById(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(userService.getUserById(id));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping
    public ResponseEntity<UserDTO> createUser(@RequestBody User user) {
        UserDTO created = userService.createUser(user);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserDTO> updateUser(@PathVariable Long id, @RequestBody User user) {
        try {
            return ResponseEntity.ok(userService.updateUser(id, user));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        try {
            userService.deleteUser(id);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PutMapping("/{id}/profile")
    public ResponseEntity<?> updateProfile(@PathVariable Long id, @RequestBody UpdateProfileDTO dto, Authentication authentication) {
        if (!userService.findUserById(id).getEmail().equals(authentication.getName())) {
            throw new org.springframework.security.access.AccessDeniedException("Accès refusé.");
        }
        try {
            return ResponseEntity.ok(userService.updateProfile(id, dto));
        } catch (RuntimeException e) {
            if ("User not found".equals(e.getMessage())) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.badRequest().body(Map.of(
                    "message", e.getMessage() != null ? e.getMessage() : "Erreur lors de la mise à jour du profil.",
                    "error", e.getMessage() != null ? e.getMessage() : "Erreur lors de la mise à jour du profil."
            ));
        }
    }

    @PatchMapping("/{id}/verify-identity")
    public ResponseEntity<UserDTO> verifyIdentity(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body,
            @RequestParam(required = false) String url) {
        try {
            String documentUrl = null;
            if (body != null) {
                documentUrl = body.getOrDefault("identityDocumentUrl", body.get("documentUrl"));
            }
            if (documentUrl == null || documentUrl.isBlank()) {
                documentUrl = url;
            }
            if (documentUrl == null || documentUrl.isBlank()) {
                return ResponseEntity.badRequest().build();
            }
            return ResponseEntity.ok(userService.uploadIdentityDocument(id, documentUrl));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PatchMapping("/{id}/upload-cin")
    public ResponseEntity<UserDTO> uploadCin(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body) {
        try {
            String cinUrl = body != null ? body.get("cinUrl") : null;
            if (cinUrl == null && body != null) {
                cinUrl = body.getOrDefault("identityDocumentUrl", body.get("documentUrl"));
            }
            return ResponseEntity.ok(userService.uploadCin(id, cinUrl));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
