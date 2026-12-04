package com.realestate.backend.controller;

import com.realestate.backend.entity.SupportMessage;
import com.realestate.backend.repository.SupportMessageRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class SupportController {
    private final SupportMessageRepository messages;
    public record SupportRequest(@NotBlank @Size(max = 150) String subject, @NotBlank @Size(max = 5000) String message) {}

    @PostMapping("/api/support/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public void submit(@Valid @RequestBody SupportRequest request, Authentication auth) {
        SupportMessage entry = new SupportMessage();
        entry.setSenderEmail(auth.getName());
        entry.setSubject(request.subject().trim());
        entry.setMessage(request.message().trim());
        messages.save(entry);
    }

    @GetMapping("/api/admin/support/messages")
    public List<SupportMessage> list() { return messages.findAllByOrderByCreatedAtDesc(); }
}
