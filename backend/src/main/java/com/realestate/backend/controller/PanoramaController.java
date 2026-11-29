package com.realestate.backend.controller;

import com.realestate.backend.service.PanoramaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;

@RestController @RequestMapping("/api/owner") @RequiredArgsConstructor
public class PanoramaController {
    private final PanoramaService service;
    @PostMapping(value = "/{type}/{id}/panorama", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> upload(@PathVariable String type, @PathVariable Long id, @RequestParam("file") MultipartFile file, @RequestParam(defaultValue = "0") int slot, Authentication auth) {
        try { return ResponseEntity.ok(update(type, id, auth.getName(), file, false, slot)); }
        catch (IllegalArgumentException e) { return ResponseEntity.badRequest().body(Map.of("message", e.getMessage())); }
    }
    @DeleteMapping("/{type}/{id}/panorama")
    public ResponseEntity<?> remove(@PathVariable String type, @PathVariable Long id, @RequestParam(defaultValue = "0") int slot, Authentication auth) {
        try { return ResponseEntity.ok(update(type, id, auth.getName(), null, true, slot)); }
        catch (IllegalArgumentException e) { return ResponseEntity.badRequest().body(Map.of("message", e.getMessage())); }
    }
    private Object update(String type, Long id, String email, MultipartFile file, boolean remove, int slot) {
        return switch (type) {
            case "properties" -> service.property(id, email, file, remove, slot);
            case "residences" -> service.residence(id, email, file, remove, slot);
            default -> throw new IllegalArgumentException("Type d'annonce invalide.");
        };
    }
}
