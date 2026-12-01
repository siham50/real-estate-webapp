package com.realestate.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;

@Entity
@Table(name = "google_registrations")
@Getter
@Setter
public class GoogleRegistration {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String subject;
    private String purpose;
    @Column(nullable = false, length = 100)
    private String email;
    @Column(nullable = false, unique = true, length = 36)
    private String challengeId;
    private String codeHash;
    @Column(unique = true, length = 64)
    private String ticketHash;
    private int attempts;
    private Instant sentAt;
    private Instant expiresAt;
    private String targetSubject;
    private String targetNonce;
    private Integer ownerRevision;
}
