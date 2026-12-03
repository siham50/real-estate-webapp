package com.realestate.backend.service;

import com.realestate.backend.entity.*;
import com.realestate.backend.entity.enums.Role;
import com.realestate.backend.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MessageServiceTest {
    private final MessageRepository messages = mock(MessageRepository.class);
    private final ConversationRepository conversations = mock(ConversationRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final NotificationService notifications = mock(NotificationService.class);
    private final ConversationPresenceService presence = mock(ConversationPresenceService.class);
    private final MessageService service = new MessageService(messages, conversations, users, new MessagePolicy(), notifications, presence);
    private final User client = User.builder().id(1L).email("client@example.com").role(Role.CLIENT).build();
    private final User other = User.builder().id(2L).email("other@example.com").role(Role.PROFESSIONAL).build();

    @BeforeEach void setup() {
        ReflectionTestUtils.setField(service, "perMinute", 20);
        ReflectionTestUtils.setField(service, "perHour", 100);
        when(users.findByEmailForUpdate(client.getEmail())).thenReturn(Optional.of(client));
        when(conversations.findById(7L)).thenReturn(Optional.of(Conversation.builder().id(7L).user1(client).user2(other).build()));
    }
    private Message request(String text) { return Message.builder().conversationId(7L).senderId(2L).content(text).timestamp(LocalDateTime.MIN).build(); }
    @Test void usesAuthenticatedSenderAndServerGeneratedMessage() {
        when(messages.save(any())).thenAnswer(inv -> inv.getArgument(0));
        var result = service.sendMessage(request("Bonjour"), client.getEmail());
        assertEquals(1L, result.getSender().getId());
        verify(messages).save(argThat(m -> m.getTimestamp() == null && m.getSender().getId().equals(1L)));
        verify(notifications).queueMessageEmail(other, client);
    }
    @Test void queuesEmailForOtherParticipantWhenSecondParticipantSends() {
        when(users.findByEmailForUpdate(other.getEmail())).thenReturn(Optional.of(other));
        when(messages.save(any())).thenAnswer(inv -> inv.getArgument(0));
        service.sendMessage(request("Bonjour"), other.getEmail());
        verify(notifications).queueMessageEmail(client, other);
    }
    @Test void doesNotQueueEmailWhenRecipientIsPresentInConversation() {
        when(messages.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(presence.isPresent(7L, other.getId())).thenReturn(true);
        service.sendMessage(request("Bonjour"), client.getEmail());
        verify(messages).save(any());
        verifyNoInteractions(notifications);
    }
    @Test void rejectsWhenMinuteOrHourLimitReached() {
        when(messages.countBySenderIdAndTimestampAfter(eq(1L), any())).thenReturn(20L);
        assertThrows(MessageRateLimitException.class, () -> service.sendMessage(request("Bonjour"), client.getEmail()));
        verify(messages, never()).save(any());
        verifyNoInteractions(notifications);
    }
    @Test void rejectsSensitiveContentWithoutSaving() {
        assertThrows(IllegalArgumentException.class, () -> service.sendMessage(request("password: secret123"), client.getEmail()));
        verify(messages, never()).save(any());
        verifyNoInteractions(notifications);
    }
    @Test void preventsNonParticipantsFromReadingAndSending() {
        var stranger = User.builder().id(3L).email("stranger@example.com").role(Role.CLIENT).build();
        when(users.findByEmailForUpdate(stranger.getEmail())).thenReturn(Optional.of(stranger));
        assertThrows(AccessDeniedException.class, () -> service.sendMessage(request("Bonjour"), stranger.getEmail()));
        assertThrows(AccessDeniedException.class, () -> service.getMessagesByConversationId(7L, stranger.getEmail()));
        assertThrows(AccessDeniedException.class, () -> service.updatePresence(7L, stranger.getEmail(), "4afc4d78-8427-4004-9962-33fb9b52c012", true));
        verify(messages, never()).save(any());
    }
    @Test void marksOnlyReceivedMessagesUpToLastDisplayedMessage() {
        Message displayed = Message.builder().id(10L).sender(other).isRead(false).build();
        Message newer = Message.builder().id(12L).sender(other).isRead(false).build();
        Message own = Message.builder().id(9L).sender(client).isRead(false).build();
        when(messages.findByConversationIdAndIsReadFalse(7L)).thenReturn(List.of(displayed, newer, own));
        service.markMessagesAsRead(7L, client.getEmail(), 10L);
        assertTrue(displayed.isRead());
        assertFalse(newer.isRead());
        assertFalse(own.isRead());
    }
}
