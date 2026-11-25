package com.realestate.backend.controller;

import com.realestate.backend.dto.AdminStatsDTO;
import com.realestate.backend.dto.PropertyDTO;
import com.realestate.backend.dto.ResidenceDTO;
import com.realestate.backend.dto.UserDTO;
import com.realestate.backend.dto.ModerationActionDTO;
import com.realestate.backend.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(originPatterns = "*", allowCredentials = "true")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    public record ModerationRequest(String reason) {}

    @GetMapping("/moderation-actions")
    public List<ModerationActionDTO> moderationActions() { return adminService.getModerationActions(); }

    @PatchMapping("/properties/{id}/show")
    public ResponseEntity<?> showProperty(@PathVariable Long id, Authentication auth) {
        try { return ResponseEntity.ok(adminService.showProperty(id, auth.getName())); }
        catch (IllegalArgumentException | IllegalStateException e) { return ResponseEntity.badRequest().body(Map.of("message", e.getMessage())); }
    }

    @PostMapping("/listings/{type}/{id}/{action}")
    public ResponseEntity<?> moderateListing(@PathVariable String type, @PathVariable Long id, @PathVariable String action,
            @RequestBody ModerationRequest request, Authentication auth) {
        try {
            adminService.moderateListing(type, id, action, request.reason(), auth.getName());
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PatchMapping("/residences/{id}/toggle-availability")
    public ResponseEntity<?> toggleResidenceAvailability(@PathVariable Long id, Authentication auth) {
        try {
            return ResponseEntity.ok(adminService.toggleResidenceAvailability(id, auth.getName()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/stats")
    public ResponseEntity<AdminStatsDTO> getStats() {
        return ResponseEntity.ok(adminService.getAdminStats());
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<UserDTO> updateUserStatus(
            @PathVariable Long id,
            @RequestParam("isActive") boolean isActive,
            @RequestBody(required = false) ModerationRequest request, Authentication auth) {
        try {
            return ResponseEntity.ok(adminService.changeUserStatus(id, isActive, request != null ? request.reason() : null, auth.getName()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PatchMapping("/verify/{userId}")
    public ResponseEntity<UserDTO> verifyUser(@PathVariable Long userId) {
        try {
            return ResponseEntity.ok(adminService.verifyUser(userId));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/pending-listings")
    public ResponseEntity<Map<String, Object>> getPendingListings() {
        return ResponseEntity.ok(adminService.getPendingListings());
    }

    @GetMapping("/pending-residences")
    public ResponseEntity<List<ResidenceDTO>> getPendingResidences() {
        return ResponseEntity.ok(adminService.getPendingResidences());
    }

    @GetMapping("/pending-properties")
    public ResponseEntity<List<PropertyDTO>> getPendingProperties() {
        return ResponseEntity.ok(adminService.getPendingProperties());
    }

    @PatchMapping({"/approve-property/{id}", "/verify-property/{id}", "/verify-listing/property/{id}"})
    public ResponseEntity<PropertyDTO> approveProperty(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(adminService.approveProperty(id));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PatchMapping({"/reject-property/{id}", "/reject-listing/property/{id}"})
    public ResponseEntity<PropertyDTO> rejectPropertyListing(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(adminService.rejectProperty(id));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PatchMapping({"/approve-residence/{id}", "/verify-residence/{id}", "/verify-listing/residence/{id}"})
    public ResponseEntity<ResidenceDTO> approveResidence(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(adminService.approveResidence(id));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PatchMapping({"/reject-residence/{id}", "/reject-listing/residence/{id}"})
    public ResponseEntity<ResidenceDTO> rejectResidenceListing(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(adminService.rejectResidence(id));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
