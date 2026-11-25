package com.realestate.backend.dto;

import java.time.LocalDateTime;

public record ModerationActionDTO(Long id, String action, String targetType, Long targetId,
                                  String targetName, String reason, LocalDateTime createdAt) {}
