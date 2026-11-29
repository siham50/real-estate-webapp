package com.realestate.backend.repository;

import com.realestate.backend.entity.GoogleRegistration;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.Optional;

public interface GoogleRegistrationRepository extends JpaRepository<GoogleRegistration, Long> {
    @Modifying
    @Query("delete from GoogleRegistration p where p.expiresAt < :now")
    void deleteExpired(@Param("now") Instant now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<GoogleRegistration> findBySubject(String subject);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<GoogleRegistration> findByChallengeId(String challengeId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<GoogleRegistration> findByTicketHash(String ticketHash);
}
