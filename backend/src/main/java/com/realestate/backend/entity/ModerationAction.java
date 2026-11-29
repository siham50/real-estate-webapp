package com.realestate.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ModerationAction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false) private String adminEmail;
    @Column(nullable = false) private String action;
    @Column(nullable = false) private String targetType;
    @Column(nullable = false) private Long targetId;
    private String targetName;
    @Column(nullable = false, columnDefinition = "TEXT") private String reason;
    @Column(nullable = false) private LocalDateTime createdAt;
}
