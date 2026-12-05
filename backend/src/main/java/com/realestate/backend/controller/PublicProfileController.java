package com.realestate.backend.controller;

import com.realestate.backend.entity.User;
import com.realestate.backend.entity.enums.Role;
import com.realestate.backend.entity.enums.VerificationStatus;
import com.realestate.backend.repository.AgencyProfileRepository;
import com.realestate.backend.repository.PropertyRepository;
import com.realestate.backend.repository.ResidenceRepository;
import com.realestate.backend.repository.ReviewRepository;
import com.realestate.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/public/profiles")
@RequiredArgsConstructor
public class PublicProfileController {
    private final UserRepository users;
    private final AgencyProfileRepository agencies;
    private final PropertyRepository properties;
    private final ResidenceRepository residences;
    private final ReviewRepository reviews;
    private final com.realestate.backend.service.FileStorageService fileStorage;

    public record PublicProfile(Long id, String firstName, String lastName, String companyName, Role role,
                                boolean verified, long reviewCount, Double averageRating, String profileImageUrl, String bio, java.time.LocalDateTime createdAt) {}

    private PublicProfile profile(User user) {
        var agency = agencies.findByUserId(user.getId()).orElse(null);
        var ownerReviews = reviews.findByTargetUserId(user.getId());
        double average = ownerReviews.stream().mapToInt(r -> r.getRating()).average().orElse(0);
        long published = properties.findByOwnerIdAndIsDeletedFalse(user.getId()).stream().filter(p -> p.getVerificationStatus() == VerificationStatus.VERIFIED).count()
            + residences.findByOwnerIdAndIsDeletedFalse(user.getId()).stream().filter(r -> r.getVerificationStatus() == VerificationStatus.VERIFIED).count();
        boolean verified = user.getRole() == Role.PROFESSIONAL ? agency != null && agency.isVerified()
            : user.getRole() == Role.CLIENT && published > 10 && ownerReviews.size() >= 5 && average >= 4;
        return new PublicProfile(user.getId(), user.getFirstName(), user.getLastName(), agency == null ? null : agency.getCompanyName(), user.getRole(), verified, ownerReviews.size(), ownerReviews.isEmpty() ? null : average, user.getProfileImageUrl(), user.getBio(), user.getCreatedAt());
    }

    public record BioRequest(String bio) {}

    @PutMapping("/me/bio")
    @Transactional
    public void updateBio(@RequestBody BioRequest request, org.springframework.security.core.Authentication authentication) {
        String bio = request.bio() == null ? "" : request.bio().trim();
        if (bio.length() > 1000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La description ne doit pas dépasser 1 000 caractères.");
        User user = users.findByEmail(authentication.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        user.setBio(bio);
        users.save(user);
    }

    @PostMapping(value = "/me/images/{kind}", consumes = "multipart/form-data")
    @Transactional
    public java.util.Map<String, String> upload(@PathVariable String kind, @RequestParam("file") org.springframework.web.multipart.MultipartFile file, org.springframework.security.core.Authentication authentication) throws java.io.IOException {
        if (!kind.equals("profile")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if (file.isEmpty() || file.getSize() > 5 * 1024 * 1024 || !("image/jpeg".equals(file.getContentType()) || "image/png".equals(file.getContentType()))) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image JPEG ou PNG de 5 Mo maximum requise.");
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(filename.endsWith(".jpg") || filename.endsWith(".jpeg") || filename.endsWith(".png"))) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Extension d’image invalide.");
        try (var stream = javax.imageio.ImageIO.createImageInputStream(file.getInputStream())) {
            var readers = javax.imageio.ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image invalide.");
            var reader = readers.next();
            try {
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                boolean png = "png".equals(format) && filename.endsWith(".png") && "image/png".equals(file.getContentType());
                boolean jpeg = "jpeg".equals(format) && (filename.endsWith(".jpg") || filename.endsWith(".jpeg")) && "image/jpeg".equals(file.getContentType());
                if (!png && !jpeg) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le format de l’image ne correspond pas au fichier.");
                reader.setInput(stream);
                if ((long) reader.getWidth(0) * reader.getHeight(0) > 25_000_000L) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dimensions d’image trop grandes.");
            }
            finally { reader.dispose(); }
        }
        User user = users.findByEmail(authentication.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        String url = fileStorage.storeFile(file);
        user.setProfileImageUrl(url);
        users.save(user);
        return java.util.Map.of("profileImageUrl", url);
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public PublicProfile get(@PathVariable Long id) {
        User user = users.findById(id).filter(u -> u.isActive() && (u.getRole() == Role.CLIENT || u.getRole() == Role.PROFESSIONAL))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return profile(user);
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<PublicProfile> search(@RequestParam String query) {
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (q.length() < 2) return List.of();
        return users.findAll().stream().filter(u -> u.isActive() && (u.getRole() == Role.CLIENT || u.getRole() == Role.PROFESSIONAL))
            .filter(u -> (u.getFirstName() + " " + u.getLastName()).toLowerCase(Locale.ROOT).contains(q)
                || (u.getRole() == Role.PROFESSIONAL && agencies.findByUserId(u.getId()).map(a -> a.getCompanyName().toLowerCase(Locale.ROOT).contains(q)).orElse(false)))
            .limit(20).map(this::profile).toList();
    }
}
