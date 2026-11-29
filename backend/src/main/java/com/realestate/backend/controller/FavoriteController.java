package com.realestate.backend.controller;

import com.realestate.backend.dto.PropertyDTO;
import com.realestate.backend.service.FavoriteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController @RequestMapping("/api/favorites") @RequiredArgsConstructor
public class FavoriteController {
    private final FavoriteService service;
    @GetMapping public List<PropertyDTO> list(Authentication auth) { return service.list(auth.getName()); }
    @PutMapping("/{id}") public ResponseEntity<?> add(@PathVariable Long id, Authentication auth) {
        try { service.add(auth.getName(), id); return ResponseEntity.noContent().build(); }
        catch (IllegalArgumentException e) { return ResponseEntity.badRequest().body(Map.of("message", e.getMessage())); }
    }
    @DeleteMapping("/{id}") public ResponseEntity<Void> remove(@PathVariable Long id, Authentication auth) {
        service.remove(auth.getName(), id); return ResponseEntity.noContent().build();
    }
}
