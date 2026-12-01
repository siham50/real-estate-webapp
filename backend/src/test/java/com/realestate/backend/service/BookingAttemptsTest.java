package com.realestate.backend.service;

import com.realestate.backend.entity.*;
import com.realestate.backend.entity.enums.*;
import com.realestate.backend.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = {"spring.datasource.url=jdbc:h2:mem:booking-attempts;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
        "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(BookingService.class)
class BookingAttemptsTest {
    @Autowired UserRepository users;
    @Autowired PropertyRepository properties;
    @Autowired AvailabilityRepository availabilities;
    @Autowired BookingService service;
    @MockBean NotificationService notifications;

    @Test void permitsOnlyOneNewBookingAfterCancellationEvenWhenSlotIsReused() {
        User client = users.save(User.builder().firstName("A").lastName("B").email("a@example.test")
                .phone("123").password("x").role(Role.CLIENT).build());
        User owner = users.save(User.builder().firstName("C").lastName("D").email("b@example.test")
                .phone("456").password("x").role(Role.PROFESSIONAL).build());
        Property property = properties.save(Property.builder().owner(owner).title("Bien").type(PropertyType.HOUSE)
                .purpose(PropertyPurpose.SALE).price(BigDecimal.TEN).surfaceArea(100.0)
                .address("Rue").city("Rabat").isAvailable(true).build());
        Availability slot = availabilities.save(Availability.builder().user(owner).date(LocalDate.now().plusDays(1))
                .startTime(LocalTime.of(10, 0)).endTime(LocalTime.of(11, 0)).build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(client.getEmail(), null));
        try {
            Booking first = new Booking();
            first.setClientId(client.getId());
            first.setPropertyId(property.getId());
            first.setAvailabilityId(slot.getId());
            Long firstId = service.createBooking(first).getId();
            assertThrows(IllegalStateException.class, () -> service.createBooking(first));
            Availability proposed = availabilities.save(Availability.builder().user(owner).date(LocalDate.now().plusDays(2))
                    .startTime(LocalTime.of(10, 0)).endTime(LocalTime.of(11, 0)).build());
            service.rescheduleBooking(firstId, proposed.getId());
            service.respondToReschedule(firstId, false);
            Long secondId = service.createBooking(first).getId();
            service.updateBookingStatus(secondId, BookingStatus.CANCELLED, "Annulée par le propriétaire");
            assertThrows(IllegalStateException.class, () -> service.createBooking(first));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
