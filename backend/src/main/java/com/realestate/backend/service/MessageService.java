package com.realestate.backend.service;

import com.realestate.backend.dto.MessageDTO;
import com.realestate.backend.dto.mapper.DtoMapper;
import com.realestate.backend.entity.Conversation;
import com.realestate.backend.entity.Message;
import com.realestate.backend.entity.User;
import com.realestate.backend.repository.ConversationRepository;
import com.realestate.backend.repository.MessageRepository;
import com.realestate.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import com.realestate.backend.entity.enums.Role;

@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageRepository messageRepository;
    private final ConversationRepository conversationRepository;
    private final UserRepository userRepository;
    private final MessagePolicy messagePolicy;
    private final NotificationService notificationService;
    private final ConversationPresenceService presence;
    @Value("${urbanet.messaging.client-per-minute:20}") private int perMinute;
    @Value("${urbanet.messaging.client-per-hour:100}") private int perHour;

    @Transactional
    public MessageDTO sendMessage(Message message, String email) {
        Long conversationId = message.getResolvedConversationId();

        if (conversationId == null) {
            throw new IllegalArgumentException("La conversation est requise.");
        }

        if (message.getContent() == null || message.getContent().trim().isEmpty()) {
            throw new IllegalArgumentException("Le contenu du message ne peut pas être vide");
        }

        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new RuntimeException("Conversation introuvable avec l'id : " + conversationId));

        User sender = userRepository.findByEmailForUpdate(email)
                .orElseThrow(() -> new AccessDeniedException("Compte introuvable."));
        Long senderId = sender.getId();

        // Vérifier que l'expéditeur fait bien partie de la conversation
        boolean isParticipant = (conversation.getUser1() != null && Objects.equals(conversation.getUser1().getId(), senderId)) ||
                                (conversation.getUser2() != null && Objects.equals(conversation.getUser2().getId(), senderId));
        if (!isParticipant) {
            throw new AccessDeniedException("Accès à cette conversation refusé.");
        }

        String content = message.getContent().trim();
        if (content.length() > 4000) throw new IllegalArgumentException("Le message ne peut pas dépasser 4 000 caractères.");
        if (sender.getRole() == Role.CLIENT) {
            LocalDateTime now = LocalDateTime.now();
            if (messageRepository.countBySenderIdAndTimestampAfter(senderId, now.minusMinutes(1)) >= perMinute)
                throw new MessageRateLimitException("Limite de messages atteinte. Réessayez dans une minute.");
            if (messageRepository.countBySenderIdAndTimestampAfter(senderId, now.minusHours(1)) >= perHour)
                throw new MessageRateLimitException("Limite de messages atteinte. Réessayez plus tard.");
        }
        if (messagePolicy.containsSensitiveContent(content))
            throw new IllegalArgumentException("Message non envoyé : ne partagez pas de numéro de carte, mot de passe ou code de vérification.");

        Message saved = messageRepository.save(Message.builder().conversation(conversation).sender(sender).content(content).isRead(false).build());
        User recipient = Objects.equals(conversation.getUser1().getId(), senderId) ? conversation.getUser2() : conversation.getUser1();
        if (!presence.isPresent(conversationId, recipient.getId())) notificationService.queueMessageEmail(recipient, sender);
        return DtoMapper.toMessageDTO(saved);
    }

    private Conversation requireParticipant(Long conversationId, String email) {
        Conversation conversation = conversationRepository.findById(conversationId).orElseThrow(() -> new IllegalArgumentException("Conversation introuvable."));
        if (!conversation.getUser1().getEmail().equals(email) && !conversation.getUser2().getEmail().equals(email))
            throw new AccessDeniedException("Accès à cette conversation refusé.");
        return conversation;
    }

    public void updatePresence(Long conversationId, String email, String tabId, boolean active) {
        Conversation conversation = requireParticipant(conversationId, email);
        User user = conversation.getUser1().getEmail().equals(email) ? conversation.getUser1() : conversation.getUser2();
        if (active) presence.touch(conversationId, user.getId(), tabId);
        else presence.leave(conversationId, user.getId(), tabId);
    }

    @Transactional(readOnly = true)
    public List<MessageDTO> getMessagesByConversationId(Long conversationId, String email) {
        requireParticipant(conversationId, email);

        return messageRepository.findByConversationIdOrderByTimestampAsc(conversationId).stream()
                .map(DtoMapper::toMessageDTO)
                .toList();
    }

    @Transactional
    public void markMessagesAsRead(Long conversationId, String email, Long throughId) {
        requireParticipant(conversationId, email);

        List<Message> unreadMessages = messageRepository.findByConversationIdAndIsReadFalse(conversationId);
        if (!unreadMessages.isEmpty()) {
            for (Message msg : unreadMessages) {
                if (!msg.getSender().getEmail().equals(email) && (throughId == null || msg.getId() <= throughId)) msg.setRead(true);
            }
            messageRepository.saveAll(unreadMessages);
        }
    }

    @Transactional(readOnly = true)
    public long countUnreadConversations(String email) {
        return messageRepository.countUnreadConversations(email);
    }
}
