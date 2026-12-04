package com.realestate.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;

@Entity
@Table(name = "support_messages")
@Getter @Setter
public class SupportMessage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 254)
    private String senderEmail;
    @Column(nullable = false, length = 150)
    private String subject;
    @Column(nullable = false, length = 5000)
    private String message;
    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
