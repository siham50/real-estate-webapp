package com.realestate.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.realestate.backend.entity.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDTO {
    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private Role role;

    @JsonProperty("isIdentityVerified")
    private Boolean isIdentityVerified;

    private String identityDocumentUrl;
    private String identityDocumentUrl2;

    @JsonProperty("isActive")
    private boolean isActive;
    private boolean voluntarilyDeactivated;
    private boolean permanentlyDeleted;

    private String companyName;
    private String bio;
    private String profileImageUrl;
    private String rcNumber;
    private String iceNumber;
    private String agencyDocumentUrl;

    private LocalDateTime createdAt;
}
