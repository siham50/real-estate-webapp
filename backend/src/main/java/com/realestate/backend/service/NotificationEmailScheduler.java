package com.realestate.backend.service;

import com.realestate.backend.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationEmailScheduler {
    private final NotificationRepository notifications;
    private final NotificationEmailDelivery delivery;

    @Scheduled(fixedDelayString = "PT15S")
    public void sendPending() {
        var ids = notifications.findEmailsToSend(LocalDateTime.now(), PageRequest.of(0, 20));
        for (Long id : ids) {
            try {
                delivery.deliver(id);
            } catch (RuntimeException e) {
                log.warn("Impossible de traiter l’e-mail de la notification {}.", id);
            }
        }
    }
}
