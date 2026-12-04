package com.realestate.backend.service;

import com.realestate.backend.entity.User;
import com.realestate.backend.entity.enums.Role;
import com.realestate.backend.repository.NotificationRepository;
import com.realestate.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DataJpaTest(properties = {"spring.datasource.url=jdbc:h2:mem:notification-mail;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
        "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({NotificationService.class, NotificationEmailDelivery.class})
class NotificationEmailTest {
    @Autowired NotificationService service;
    @Autowired NotificationEmailDelivery delivery;
    @Autowired NotificationRepository notifications;
    @Autowired UserRepository users;
    @MockBean RegistrationEmailService mail;

    @Test void queuesMessageEmailWithoutAddingBellNotification() {
        var recipient = users.save(User.builder().firstName("A").lastName("B").email("message@example.test")
                .phone("123").password("x").role(Role.CLIENT).build());
        var sender = users.save(User.builder().firstName("Karim").lastName("Benali").email("sender@example.test")
                .phone("456").password("x").role(Role.PROFESSIONAL).build());
        service.queueMessageEmail(recipient, sender);
        var ids = notifications.findEmailsToSend(LocalDateTime.now(), PageRequest.of(0, 20));
        assertEquals(1, ids.size());
        assertTrue(notifications.findByUserIdOrderByCreatedAtDesc(recipient.getId()).isEmpty());
        assertEquals(0, notifications.countByUserIdAndIsReadFalse(recipient.getId()));
        delivery.deliver(ids.get(0));
        delivery.deliver(ids.get(0));
        verify(mail, times(1)).sendMessageNotification(recipient.getEmail(), "Karim Benali vous a envoyé un nouveau message.");
    }

    @Test void retriesFailureAndSendsOnlyOnceAfterSuccess() {
        var user = users.save(User.builder().firstName("A").lastName("B").email("notify@example.test")
                .phone("123").password("x").role(Role.CLIENT).build());
        String message = "Votre visite est confirmée.";
        service.createNotification(user, message, "BOOKING");
        var ids = notifications.findEmailsToSend(LocalDateTime.now(), PageRequest.of(0, 20));
        assertEquals(1, ids.size());
        Long id = ids.get(0);
        doThrow(new IllegalStateException("SMTP")).doNothing().when(mail).sendNotification(user.getEmail(), message);
        delivery.deliver(id);
        var pending = notifications.findById(id).orElseThrow();
        assertFalse(pending.getEmailDelivered());
        assertTrue(pending.getEmailNextAttempt().isAfter(LocalDateTime.now()));
        assertTrue(notifications.findEmailsToSend(LocalDateTime.now(), PageRequest.of(0, 20)).isEmpty());
        pending.setEmailNextAttempt(LocalDateTime.now().minusSeconds(1));
        notifications.saveAndFlush(pending);
        delivery.deliver(id);
        delivery.deliver(id);
        assertTrue(notifications.findById(id).orElseThrow().getEmailDelivered());
        verify(mail, times(2)).sendNotification(user.getEmail(), message);
    }
}
