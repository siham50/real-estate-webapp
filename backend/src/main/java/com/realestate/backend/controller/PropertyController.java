package com.realestate.backend.controller;

import com.realestate.backend.dto.PropertyDTO;
import com.realestate.backend.entity.Property;
import com.realestate.backend.service.PropertyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;

@RestController
@RequestMapping("/api/properties")
@CrossOrigin(originPatterns = "*", allowCredentials = "true")
@RequiredArgsConstructor
public class PropertyController {

    private final PropertyService propertyService;

    @GetMapping
    public ResponseEntity<List<PropertyDTO>> getAllProperties() {
        return ResponseEntity.ok(propertyService.getAllProperties());
    }

    @GetMapping({"/owner/{ownerId}", "/user/{ownerId}"})
    public ResponseEntity<List<PropertyDTO>> getPropertiesByOwner(@PathVariable Long ownerId, Authentication auth) {
        return ResponseEntity.ok(propertyService.getPropertiesByOwnerId(ownerId, auth == null ? null : auth.getName()));
    }

    @GetMapping("/search")
    public ResponseEntity<List<PropertyDTO>> searchProperties(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String purpose,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String sort
    ) {
        try { return ResponseEntity.ok(propertyService.searchProperties(city, type, purpose, minPrice, maxPrice, sort)); }
        catch (IllegalArgumentException e) { return ResponseEntity.badRequest().build(); }
    }

    @GetMapping("/{id}")
    public ResponseEntity<PropertyDTO> getPropertyById(@PathVariable Long id, Authentication auth) {
        try {
            var owner = propertyService.findPropertyById(id).getOwner();
            boolean ownerCanView = owner != null && Boolean.TRUE.equals(owner.getVoluntarilyDeactivated()) && auth != null && owner.getEmail().equals(auth.getName());
            if ((owner == null || !owner.isActive()) && !ownerCanView && (auth == null || auth.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("ROLE_ADMIN")))) return ResponseEntity.notFound().build();
            PropertyDTO property = propertyService.getPropertyById(id);
            if (property.isArchived() && (auth == null || (!auth.getName().equals(property.getOwner().getEmail()) && auth.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))))) return ResponseEntity.notFound().build();
            return ResponseEntity.ok(property);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping
    public ResponseEntity<?> createProperty(@RequestBody Property property) {
        try {
            PropertyDTO created = propertyService.createProperty(property);
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", e.getMessage() != null ? e.getMessage() : "Erreur lors de la création du bien.",
                    "error", e.getMessage() != null ? e.getMessage() : "Erreur lors de la création du bien."
            ));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateProperty(@PathVariable Long id, @RequestBody Property property) {
        try {
            return ResponseEntity.ok(propertyService.updateProperty(id, property));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProperty(@PathVariable Long id) {
        try {
            propertyService.deleteProperty(id);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PatchMapping("/{id}/toggle-availability")
    public ResponseEntity<PropertyDTO> toggleAvailability(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(propertyService.toggleAvailability(id));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/all")
    public ResponseEntity<List<PropertyDTO>> getAllPropertiesAdmin() {
        return ResponseEntity.ok(propertyService.getAllPropertiesAdmin());
    }

    @DeleteMapping("/{id}/hard")
    public ResponseEntity<Void> hardDeleteProperty(@PathVariable Long id) {
        try {
            propertyService.hardDeleteProperty(id);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PatchMapping("/{id}/view")
    public ResponseEntity<PropertyDTO> incrementViews(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(propertyService.incrementViews(id));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
