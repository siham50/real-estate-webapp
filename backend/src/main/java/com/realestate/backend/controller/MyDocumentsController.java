package com.realestate.backend.controller;

import com.realestate.backend.entity.User;
import com.realestate.backend.repository.AgencyProfileRepository;
import com.realestate.backend.repository.PropertyRepository;
import com.realestate.backend.repository.ResidenceRepository;
import com.realestate.backend.repository.UserRepository;
import com.realestate.backend.service.FileStorageService;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.net.URI;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@RestController
@RequestMapping("/api/owner/documents")
@RequiredArgsConstructor
public class MyDocumentsController {
    private final UserRepository users;
    private final AgencyProfileRepository agencies;
    private final PropertyRepository properties;
    private final ResidenceRepository residences;
    private final FileStorageService storage;

    public record DocumentGroup(String type, long listingId, String title, @JsonIgnore List<String> documents) {
        @JsonProperty("count") public int count() { return documents.size(); }
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<DocumentGroup> list(Authentication auth) {
        User user = users.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        List<DocumentGroup> result = new ArrayList<>();
        add(result, "identity", 0, "Documents d’identité", List.of(nullToEmpty(user.getIdentityDocumentUrl()), nullToEmpty(user.getIdentityDocumentUrl2())));
        agencies.findByUserId(user.getId()).ifPresent(a -> add(result, "agency", 0, "Documents légaux de l’agence", split(a.getDocumentUrl())));
        properties.findByOwnerIdAndIsDeletedFalse(user.getId()).forEach(p -> {
            List<String> urls = new ArrayList<>();
            if (p.getDocuments() != null) p.getDocuments().forEach(d -> urls.add(d.getDocumentUrl()));
            urls.add(p.getDocumentUrl());
            add(result, "property", p.getId(), "Bien : " + p.getTitle(), urls);
        });
        residences.findByOwnerIdAndIsDeletedFalse(user.getId()).forEach(r -> {
            List<String> urls = new ArrayList<>();
            if (r.getDocuments() != null) r.getDocuments().forEach(d -> urls.add(d.getDocumentUrl()));
            urls.add(r.getDocumentUrl());
            add(result, "residence", r.getId(), "Résidence : " + r.getName(), urls);
        });
        return result;
    }

    private static String nullToEmpty(String value) { return value == null ? "" : value; }
    private static List<String> split(String value) { return value == null ? List.of() : List.of(value.split(",")); }
    private static void add(List<DocumentGroup> groups, String type, long id, String title, List<String> values) {
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (String value : values) if (value != null && !value.isBlank()) unique.add(value.trim());
        if (!unique.isEmpty()) groups.add(new DocumentGroup(type, id, title, List.copyOf(unique)));
    }

    @GetMapping("/{type}/{listingId}/{index}")
    @Transactional(readOnly = true)
    public ResponseEntity<Resource> view(Authentication auth, @PathVariable String type, @PathVariable long listingId, @PathVariable int index) {
        DocumentGroup group = list(auth).stream().filter(g -> g.type().equals(type) && g.listingId() == listingId).findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (index < 0 || index >= group.documents().size()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        String url = group.documents().get(index);
        try {
            String path = URI.create(url).getPath();
            String fileName = path.substring(path.lastIndexOf('/') + 1);
            Resource file = storage.loadFileAsResource(fileName);
            if (file == null || !file.exists() || !file.isReadable()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            String mime = Files.probeContentType(file.getFile().toPath());
            if (!List.of("application/pdf", "image/jpeg", "image/png", "image/webp").contains(mime)) mime = "application/octet-stream";
            return ResponseEntity.ok().contentType(MediaType.parseMediaType(mime)).header(HttpHeaders.CACHE_CONTROL, "no-store").header("X-Content-Type-Options", "nosniff").body(file);
        } catch (ResponseStatusException e) { throw e; }
        catch (Exception e) { throw new ResponseStatusException(HttpStatus.NOT_FOUND); }
    }
}
