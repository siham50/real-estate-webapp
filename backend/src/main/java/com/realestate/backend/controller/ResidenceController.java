package com.realestate.backend.controller;

import com.realestate.backend.dto.ResidenceDTO;
import com.realestate.backend.entity.Residence;
import com.realestate.backend.service.ResidenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;

@RestController
@RequestMapping("/api/residences")
@CrossOrigin(originPatterns = "*", allowCredentials = "true")
@RequiredArgsConstructor
public class ResidenceController {

    private final ResidenceService residenceService;

    @GetMapping("/all")
    public ResponseEntity<List<ResidenceDTO>> getAllResidencesForAdmin() {
        return ResponseEntity.ok(residenceService.getAllResidencesForAdmin());
    }

    @GetMapping
    public ResponseEntity<List<ResidenceDTO>> getAllResidences() {
        return ResponseEntity.ok(residenceService.getAllResidences());
    }

    @GetMapping({"/owner/{ownerId}", "/user/{ownerId}"})
    public ResponseEntity<List<ResidenceDTO>> getResidencesByOwner(@PathVariable Long ownerId, Authentication auth) {
        return ResponseEntity.ok(residenceService.getResidencesByOwnerId(ownerId, auth == null ? null : auth.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResidenceDTO> getResidenceById(@PathVariable Long id, Authentication auth) {
        try {
            var owner = residenceService.findResidenceById(id).getOwner();
            boolean ownerCanView = owner != null && Boolean.TRUE.equals(owner.getVoluntarilyDeactivated()) && auth != null && owner.getEmail().equals(auth.getName());
            if ((owner == null || !owner.isActive()) && !ownerCanView && (auth == null || auth.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("ROLE_ADMIN")))) return ResponseEntity.notFound().build();
            ResidenceDTO residence = residenceService.getResidenceById(id);
            if (residence.isArchived() && (auth == null || (!auth.getName().equals(residence.getOwner().getEmail()) && auth.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))))) return ResponseEntity.notFound().build();
            return ResponseEntity.ok(residence);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping
    public ResponseEntity<?> createResidence(@RequestBody Residence residence) {
        try {
            ResidenceDTO created = residenceService.createResidence(residence);
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", e.getMessage() != null ? e.getMessage() : "Erreur lors de la création de la résidence.",
                    "error", e.getMessage() != null ? e.getMessage() : "Erreur lors de la création de la résidence."
            ));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateResidence(@PathVariable Long id, @RequestBody Residence residence) {
        try {
            return ResponseEntity.ok(residenceService.updateResidence(id, residence));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteResidence(@PathVariable Long id) {
        try {
            residenceService.deleteResidence(id);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PatchMapping("/{id}/toggle-availability")
    public ResponseEntity<ResidenceDTO> toggleAvailability(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(residenceService.toggleAvailability(id));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PatchMapping("/{id}/view")
    public ResponseEntity<ResidenceDTO> incrementViews(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(residenceService.incrementViews(id));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
