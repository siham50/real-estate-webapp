package com.realestate.backend.service;

import com.realestate.backend.dto.ReportDTO;
import com.realestate.backend.entity.Property;
import com.realestate.backend.entity.Residence;
import com.realestate.backend.entity.User;
import com.realestate.backend.entity.enums.PropertyPurpose;
import com.realestate.backend.entity.enums.PropertyType;
import com.realestate.backend.entity.enums.Role;
import com.realestate.backend.repository.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DataJpaTest(properties = {"spring.datasource.url=jdbc:h2:mem:report-notifications;MODE=MySQL;DB_CLOSE_DELAY=-1", "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa", "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ReportService.class, NotificationService.class, NotificationEmailDelivery.class})
class ReportNotificationTest {
    @Autowired ReportService reports;
    @Autowired NotificationEmailDelivery delivery;
    @Autowired NotificationRepository notifications;
    @Autowired UserRepository users;
    @Autowired PropertyRepository properties;
    @Autowired ResidenceRepository residences;
    @MockBean RegistrationEmailService mail;

    private User account(Role role) {
        return users.save(User.builder().firstName("Utilisateur").lastName("Test").email(UUID.randomUUID() + "@example.test").password("hash").phone("123").role(role).isActive(true).build());
    }

    @ParameterizedTest
    @CsvSource({"CLIENT,PROFILE", "PROFESSIONAL,PROFILE", "CLIENT,PROPERTY", "PROFESSIONAL,PROPERTY", "CLIENT,RESIDENCE", "PROFESSIONAL,RESIDENCE"})
    void reportNotifiesTheTargetAndQueuesTheSameEmail(Role role, String kind) {
        User target = account(role);
        User reporter = account(Role.CLIENT);
        String title = "Appartement du centre";
        if (kind.equals("PROFILE")) reports.createUserReport(target.getId(), "Motif confidentiel", reporter.getEmail());
        else {
            ReportDTO input = new ReportDTO();
            input.setReason("Motif confidentiel");
            if (kind.equals("PROPERTY")) {
                var property = properties.save(Property.builder().owner(target).title(title).type(PropertyType.APARTMENT).purpose(PropertyPurpose.SALE).price(BigDecimal.TEN).surfaceArea(40d).address("Rue A").city("Rabat").build());
                input.setPropertyId(property.getId());
            } else {
                var residence = residences.save(Residence.builder().owner(target).name(title).address("Rue A").city("Rabat").build());
                input.setResidenceId(residence.getId());
            }
            reports.createListingReport(input, reporter.getEmail());
        }
        var targetNotifications = notifications.findByUserIdOrderByCreatedAtDesc(target.getId());
        assertEquals(1, targetNotifications.size());
        var notification = targetNotifications.get(0);
        assertFalse(notification.isRead());
        assertEquals(target.getEmail(), notification.getEmailRecipient());
        assertFalse(notification.getEmailDelivered());
        assertFalse(notification.getMessage().contains(reporter.getEmail()));
        assertFalse(notification.getMessage().contains("Motif confidentiel"));
        if (!kind.equals("PROFILE")) assertTrue(notification.getMessage().contains(title));
        delivery.deliver(notification.getId());
        verify(mail).sendNotification(target.getEmail(), notification.getMessage());
    }
}
