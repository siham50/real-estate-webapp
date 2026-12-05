package com.realestate.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.realestate.backend.entity.enums.Role;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "first_name", nullable = false, length = 50)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 50)
    private String lastName;

    @Column(name = "email", nullable = false, unique = true, length = 100)
    private String email;

    @JsonIgnore
    @Column(name = "password", nullable = false, length = 255)
    private String password;

    @JsonIgnore
    @Column(name = "google_subject", unique = true)
    private String googleSubject;
    @JsonIgnore private Integer passwordRevision;
    @JsonIgnore private Boolean localPasswordSet;
    @JsonIgnore private String passwordNonce;
    public int revision() { return passwordRevision == null ? 0 : passwordRevision; }
    public boolean hasUsablePassword() {
        return localPasswordSet != null ? localPasswordSet : googleSubject == null || revision() > 0;
    }

    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private Role role;

    @JsonProperty("isIdentityVerified")
    @Column(name = "is_identity_verified", nullable = true)
    private Boolean isIdentityVerified;

    @Column(name = "identity_document_url", nullable = true, columnDefinition = "LONGTEXT")
    private String identityDocumentUrl;

    @Column(name = "identity_document_url_2", columnDefinition = "LONGTEXT")
    private String identityDocumentUrl2;

    @Column(name = "profile_image_url")
    private String profileImageUrl;
    @Column(name = "banner_image_url")
    private String bannerImageUrl;
    @Column(name = "bio", length = 1000)
    private String bio;

    @JsonProperty("isActive")
    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @JsonIgnore
    private Boolean voluntarilyDeactivated;

    @JsonIgnore
    private Boolean permanentlyDeleted;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }
}
