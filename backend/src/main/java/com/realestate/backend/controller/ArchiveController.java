package com.realestate.backend.controller;

import com.realestate.backend.service.ArchiveService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/owner") @RequiredArgsConstructor
public class ArchiveController {
    private final ArchiveService service;
    @PutMapping("/properties/{id}/archive")
    public Object property(@PathVariable Long id, @RequestParam boolean archived, Authentication auth) { return service.property(id, archived, auth.getName()); }
    @PutMapping("/residences/{id}/archive")
    public Object residence(@PathVariable Long id, @RequestParam boolean archived, Authentication auth) { return service.residence(id, archived, auth.getName()); }
}
