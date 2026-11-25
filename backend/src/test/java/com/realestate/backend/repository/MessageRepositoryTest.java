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
import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest(properties = {"spring.datasource.url=jdbc:h2:mem:messagetest;MODE=MySQL;DB_CLOSE_DELAY=-1", "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa", "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MessageRepositoryTest {
    @Autowired MessageRepository messages;
    @Autowired UserRepository users;
    @Autowired ConversationRepository conversations;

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
}
