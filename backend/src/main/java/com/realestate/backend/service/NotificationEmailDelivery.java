package com.realestate.backend.service;

import com.realestate.backend.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationEmailDelivery {
    private final NotificationRepository notifications;
    private final RegistrationEmailService mail;

    @Transactional
    public void deliver(Long id) {
        var notification = notifications.findForEmail(id).orElse(null);
        if (notification == null || !Boolean.FALSE.equals(notification.getEmailDelivered())
                || (notification.getEmailNextAttempt() != null && notification.getEmailNextAttempt().isAfter(LocalDateTime.now()))) return;
        try {
            if ("MESSAGE_EMAIL".equals(notification.getType()))
                mail.sendMessageNotification(notification.getEmailRecipient(), notification.getMessage());
            else
                mail.sendNotification(notification.getEmailRecipient(), notification.getMessage());
            notification.setEmailDelivered(true);
            notification.setEmailNextAttempt(null);
        } catch (RuntimeException e) {
            notification.setEmailNextAttempt(LocalDateTime.now().plusMinutes(5));
            log.warn("L’envoi de la notification {} a échoué. Un nouvel essai est prévu.", id);
        }
    }
}
