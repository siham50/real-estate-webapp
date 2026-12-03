package com.realestate.backend.repository;

import com.realestate.backend.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Optional;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    @Query("select n.id from Notification n where n.emailDelivered = false and (n.emailNextAttempt is null or n.emailNextAttempt <= :now) order by n.id")
    List<Long> findEmailsToSend(@Param("now") LocalDateTime now, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select n from Notification n where n.id = :id")
    Optional<Notification> findForEmail(@Param("id") Long id);

    @Query("SELECT n FROM Notification n WHERE n.user.id = :userId AND (n.type IS NULL OR n.type <> 'MESSAGE_EMAIL')")
    List<Notification> findByUserId(@Param("userId") Long userId);

    @Query("SELECT n FROM Notification n WHERE n.user.id = :userId AND (n.type IS NULL OR n.type <> 'MESSAGE_EMAIL') ORDER BY n.createdAt DESC")
    List<Notification> findByUserIdOrderByCreatedAtDesc(@Param("userId") Long userId);

    @Query("SELECT n FROM Notification n WHERE n.user.id = :userId AND n.isRead = false AND (n.type IS NULL OR n.type <> 'MESSAGE_EMAIL')")
    List<Notification> findByUserIdAndIsReadFalse(@Param("userId") Long userId);

    @Query("SELECT COUNT(n) FROM Notification n WHERE n.user.id = :userId AND n.isRead = false AND (n.type IS NULL OR n.type <> 'MESSAGE_EMAIL')")
    long countByUserIdAndIsReadFalse(@Param("userId") Long userId);
}
