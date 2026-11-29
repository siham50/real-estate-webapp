package com.realestate.backend.repository;

import com.realestate.backend.entity.Message;
import com.realestate.backend.entity.User;
import com.realestate.backend.entity.Conversation;
import com.realestate.backend.entity.enums.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.math.BigDecimal;
import java.util.List;
import com.realestate.backend.entity.Property;
import com.realestate.backend.entity.Review;
import com.realestate.backend.entity.Booking;
import com.realestate.backend.entity.Availability;
import com.realestate.backend.entity.enums.PropertyType;
import com.realestate.backend.entity.enums.PropertyPurpose;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest(properties = {"spring.datasource.url=jdbc:h2:mem:messagetest;MODE=MySQL;DB_CLOSE_DELAY=-1", "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa", "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MessageRepositoryTest {
    @Autowired MessageRepository messages;
    @Autowired UserRepository users;
    @Autowired ConversationRepository conversations;
    @Autowired ReviewRepository reviews;
    @Autowired PropertyRepository properties;
    @Autowired BookingRepository bookings;
    @Autowired AvailabilityRepository availabilities;

    @Test void countsOnlyMessagesFromSenderWithinWindow() {
        User sender = users.save(User.builder().firstName("A").lastName("B").email("sender@test.example").phone("123").password("x").role(Role.CLIENT).build());
        User other = users.save(User.builder().firstName("C").lastName("D").email("other@test.example").phone("456").password("x").role(Role.CLIENT).build());
        Conversation conversation = conversations.save(Conversation.builder().user1(sender).user2(other).build());
        messages.saveAndFlush(Message.builder().conversation(conversation).sender(sender).content("Bonjour").timestamp(LocalDateTime.now().minusMinutes(2)).build());
        messages.saveAndFlush(Message.builder().conversation(conversation).sender(sender).content("Bonjour encore").timestamp(LocalDateTime.now()).build());
        messages.saveAndFlush(Message.builder().conversation(conversation).sender(other).content("Bonjour").timestamp(LocalDateTime.now()).build());
        assertEquals(1, messages.countBySenderIdAndTimestampAfter(sender.getId(), LocalDateTime.now().minusMinutes(1)));
        assertEquals(2, messages.countBySenderIdAndTimestampAfter(sender.getId(), LocalDateTime.now().minusHours(1)));
    }

    @Test void countsConversationsWithUnreadMessagesFromOtherParticipants() {
        User a = users.save(User.builder().firstName("A").lastName("B").email("a@test.example").phone("123").password("x").role(Role.CLIENT).build());
        User b = users.save(User.builder().firstName("C").lastName("D").email("b@test.example").phone("456").password("x").role(Role.CLIENT).build());
        User c = users.save(User.builder().firstName("E").lastName("F").email("c@test.example").phone("789").password("x").role(Role.CLIENT).build());
        Conversation ab = conversations.save(Conversation.builder().user1(a).user2(b).build());
        Conversation ac = conversations.save(Conversation.builder().user1(a).user2(c).build());
        Conversation bc = conversations.save(Conversation.builder().user1(b).user2(c).build());
        messages.save(Message.builder().conversation(ab).sender(b).content("Un").build());
        messages.save(Message.builder().conversation(ab).sender(b).content("Deux").build());
        messages.save(Message.builder().conversation(ac).sender(a).content("Envoyé").build());
        messages.save(Message.builder().conversation(bc).sender(b).content("Autre conversation").build());
        messages.flush();
        assertEquals(1, messages.countUnreadConversations(a.getEmail()));
        assertEquals(0, messages.countUnreadConversations(b.getEmail()));
        assertEquals(2, messages.countUnreadConversations(c.getEmail()));
    }

    @Test void calculatesRatingsForEachPropertyInsteadOfOwner() {
        User owner = users.save(User.builder().firstName("A").lastName("B").email("owner@test.example").phone("123").password("x").role(Role.CLIENT).build());
        User visitor = users.save(User.builder().firstName("C").lastName("D").email("visitor@test.example").phone("456").password("x").role(Role.CLIENT).build());
        Property first = properties.save(Property.builder().owner(owner).title("Premier").type(PropertyType.HOUSE).purpose(PropertyPurpose.SALE).price(BigDecimal.TEN).surfaceArea(100.0).address("Rue 1").city("Rabat").build());
        Property second = properties.save(Property.builder().owner(owner).title("Second").type(PropertyType.HOUSE).purpose(PropertyPurpose.SALE).price(BigDecimal.TEN).surfaceArea(100.0).address("Rue 2").city("Rabat").build());
        Availability slot = availabilities.save(Availability.builder().user(owner).date(LocalDate.now()).startTime(LocalTime.of(10, 0)).endTime(LocalTime.of(11, 0)).build());
        Booking firstBooking = bookings.save(Booking.builder().client(visitor).property(first).availability(slot).build());
        Booking secondBooking = bookings.save(Booking.builder().client(visitor).property(second).availability(slot).build());
        reviews.save(Review.builder().booking(firstBooking).client(visitor).targetUser(owner).rating(5).build());
        reviews.save(Review.builder().booking(secondBooking).client(visitor).targetUser(owner).rating(2).build());
        reviews.flush();
        var ratings = reviews.summarizeByPropertyIds(List.of(first.getId(), second.getId()));
        assertEquals(5.0, ratings.stream().filter(r -> r.getPropertyId().equals(first.getId())).findFirst().orElseThrow().getAverageRating());
        assertEquals(2.0, ratings.stream().filter(r -> r.getPropertyId().equals(second.getId())).findFirst().orElseThrow().getAverageRating());
    }
}
