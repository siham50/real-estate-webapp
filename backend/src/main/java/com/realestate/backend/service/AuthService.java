package com.realestate.backend.service;

import com.realestate.backend.dto.AuthResponse;
import com.realestate.backend.dto.LoginRequest;
import com.realestate.backend.dto.RegisterRequest;
import com.realestate.backend.entity.AgencyProfile;
import com.realestate.backend.entity.User;
import com.realestate.backend.entity.enums.Role;
import com.realestate.backend.repository.AgencyProfileRepository;
import com.realestate.backend.repository.UserRepository;
import com.realestate.backend.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final AgencyProfileRepository agencyProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        PasswordPolicy.validate(request.getPassword());
        return createAccount(request, request.getEmail(), passwordEncoder.encode(request.getPassword()), null);
    }

    AuthResponse createGoogleAccount(RegisterRequest request, String email, String subject) {
        // La colonne historique est obligatoire. Ce compte utilise exclusivement Google.
        String unusedPassword = passwordEncoder.encode(java.util.UUID.randomUUID().toString());
        return createAccount(request, email, unusedPassword, subject);
    }

    private AuthResponse createAccount(RegisterRequest request, String email, String encodedPassword, String subject) {
        if (email == null || email.isBlank()) {
            throw new RuntimeException("L'adresse email est obligatoire.");
        }

        if (userRepository.existsByEmailIgnoreCase(email.trim())) {
            throw new IllegalArgumentException("Cet email est déjà associé à un compte.");
        }

        // Détermination du rôle
        Role role = Role.CLIENT;
        if (request.getRole() != null) {
            try {
                role = Role.valueOf(request.getRole().trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                role = Role.CLIENT;
            }
        }

        if (role != Role.CLIENT && role != Role.PROFESSIONAL) {
            throw new IllegalArgumentException("Choisissez un compte client ou agence.");
        }
        if (request.getBio() != null && request.getBio().length() > 1000) throw new IllegalArgumentException("La description ne doit pas dépasser 1 000 caractères.");
        if (role == Role.PROFESSIONAL && ((request.getDocumentUrls() != null && request.getDocumentUrls().size() > 5)
                || (request.getDocumentUrls() == null && request.getDocumentUrl() != null
                && request.getDocumentUrl().split(",").length > 5)))
            throw new IllegalArgumentException("Vous pouvez ajouter au maximum 5 documents pour l’agence.");

        // Création du User
        User user = User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(email.trim())
                .googleSubject(subject)
                .password(encodedPassword)
                .phone(request.getPhone())
                .bio(request.getBio() == null ? null : request.getBio().trim())
                .role(role)
                .isActive(true)
                .isIdentityVerified(false)
                .build();

        User savedUser = userRepository.save(user);

        // Si professionnel, création de son AgencyProfile
        if (role == Role.PROFESSIONAL) {
            String docUrl = "";
            if (request.getDocumentUrls() != null && !request.getDocumentUrls().isEmpty()) {
                docUrl = String.join(",", request.getDocumentUrls());
            } else if (request.getDocumentUrl() != null) {
                docUrl = request.getDocumentUrl();
            }

            AgencyProfile agencyProfile = AgencyProfile.builder()
                    .user(savedUser)
                    .companyName(request.getCompanyName() != null ? request.getCompanyName() : "")
                    .rcNumber(request.getRcNumber() != null ? request.getRcNumber() : "")
                    .iceNumber(request.getIceNumber() != null ? request.getIceNumber() : "")
                    .documentUrl(docUrl)
                    .isVerified(false)
                    .build();

            agencyProfileRepository.save(agencyProfile);
        }

        String token = jwtService.generateToken(java.util.Map.of("revision", savedUser.revision(), "uid", savedUser.getId()), savedUser.getEmail());

        return AuthResponse.builder()
                .id(savedUser.getId())
                .email(savedUser.getEmail())
                .firstName(savedUser.getFirstName())
                .role(savedUser.getRole().name())
                .googleAccount(savedUser.getGoogleSubject() != null)
                .token(token)
                .message("Inscription réussie avec succès.")
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        if (request.getEmail() == null || request.getEmail().isBlank()) {
            throw new RuntimeException("L'adresse email est requise.");
        }

        User user = userRepository.findByEmail(request.getEmail().trim())
                .orElseThrow(() -> new RuntimeException("Email ou mot de passe incorrect."));

        if (!user.hasUsablePassword() || user.getPassword() == null) {
            throw new RuntimeException("Email ou mot de passe incorrect.");
        }

        // Vérification avec passwordEncoder.matches (avec support rétroactif si le mot de passe n'était pas encore haché)
        boolean matches = passwordEncoder.matches(request.getPassword(), user.getPassword());
        if (!matches && user.getGoogleSubject() == null && !user.getPassword().startsWith("$2") && user.getPassword().equals(request.getPassword())) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
            userRepository.save(user);
            matches = true;
        }

        if (!matches) {
            throw new RuntimeException("Email ou mot de passe incorrect.");
        }

        return signIn(user);
    }

    AuthResponse signIn(User user) {
        if (!user.isActive() && !Boolean.TRUE.equals(user.getVoluntarilyDeactivated()))
            throw new IllegalArgumentException("Votre compte est désactivé. Veuillez contacter un administrateur.");

        String token = jwtService.generateToken(java.util.Map.of("revision", user.revision(), "uid", user.getId()), user.getEmail());

        return AuthResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .role(user.getRole().name())
                .passwordConfigured(user.hasUsablePassword())
                .googleAccount(user.getGoogleSubject() != null)
                .token(token)
                .message("Connexion réussie avec succès.")
                .build();
    }
}
