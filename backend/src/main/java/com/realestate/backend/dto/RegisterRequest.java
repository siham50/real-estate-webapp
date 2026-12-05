package com.realestate.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequest {

    private String firstName;
    private String lastName;
    private String email;
    private String password;
    private String phone;
    private String role; // "CLIENT" ou "PROFESSIONAL"
    private String bio;

    // Champs optionnels pour PROFESSIONAL
    private String companyName;
    private String rcNumber;
    private String iceNumber;
    private String documentUrl;
    private List<String> documentUrls;
}
