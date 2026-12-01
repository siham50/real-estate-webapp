package com.realestate.backend.repository;

import com.realestate.backend.entity.BookingAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface BookingAttemptRepository extends JpaRepository<BookingAttempt, Long> {
    Optional<BookingAttempt> findByClientIdAndPropertyId(Long clientId, Long propertyId);
}
