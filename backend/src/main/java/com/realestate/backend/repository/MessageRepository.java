package com.realestate.backend.repository;

import com.realestate.backend.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {

    @Query("SELECT COUNT(m) FROM Message m WHERE m.sender.id = :senderId AND m.timestamp > :after")
    long countBySenderIdAndTimestampAfter(@Param("senderId") Long senderId, @Param("after") LocalDateTime after);

    @Query("SELECT COUNT(DISTINCT m.conversation.id) FROM Message m WHERE m.isRead = false AND m.sender.email <> :email AND (m.conversation.user1.email = :email OR m.conversation.user2.email = :email)")
    long countUnreadConversations(@Param("email") String email);

    @Query("SELECT m FROM Message m WHERE m.conversation.id = :conversationId ORDER BY m.timestamp ASC")
    List<Message> findByConversationIdOrderByTimestampAsc(@Param("conversationId") Long conversationId);

    @Query("SELECT m FROM Message m WHERE m.conversation.id = :conversationId AND m.isRead = false")
    List<Message> findByConversationIdAndIsReadFalse(@Param("conversationId") Long conversationId);

    @Query(value = "SELECT * FROM messages WHERE conversation_id = :conversationId ORDER BY timestamp DESC LIMIT 1", nativeQuery = true)
    Optional<Message> findFirstByConversationIdOrderByTimestampDesc(@Param("conversationId") Long conversationId);

    @Query("SELECT COUNT(m) FROM Message m WHERE m.conversation.id = :conversationId AND m.isRead = false")
    long countByConversationIdAndIsReadFalse(@Param("conversationId") Long conversationId);
}
