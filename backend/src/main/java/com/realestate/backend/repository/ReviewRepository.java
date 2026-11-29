package com.realestate.backend.repository;

import com.realestate.backend.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    interface PropertyRating {
        Long getPropertyId();
        Double getAverageRating();
        Long getReviewCount();
    }

    @Query("SELECT r.booking.property.id AS propertyId, AVG(r.rating) AS averageRating, COUNT(r) AS reviewCount FROM Review r WHERE r.booking.property.id IN :propertyIds GROUP BY r.booking.property.id")
    List<PropertyRating> summarizeByPropertyIds(@Param("propertyIds") List<Long> propertyIds);

    @Query("SELECT r FROM Review r WHERE r.targetUser.id = :targetUserId")
    List<Review> findByTargetUserId(@Param("targetUserId") Long targetUserId);

    @Query("SELECT r FROM Review r WHERE r.targetUser.id = :targetUserId ORDER BY r.createdAt DESC")
    List<Review> findByTargetUserIdOrderByCreatedAtDesc(@Param("targetUserId") Long targetUserId);

    @Query("SELECT r FROM Review r WHERE r.client.id = :clientId ORDER BY r.createdAt DESC")
    List<Review> findByClientIdOrderByCreatedAtDesc(@Param("clientId") Long clientId);

    @Query("SELECT r FROM Review r WHERE r.booking.property.id = :propertyId ORDER BY r.createdAt DESC")
    List<Review> findByPropertyIdOrderByCreatedAtDesc(@Param("propertyId") Long propertyId);

    @Query("SELECT (COUNT(r) > 0) FROM Review r WHERE r.booking.id = :bookingId")
    boolean existsByBookingId(@Param("bookingId") Long bookingId);

    @Query("SELECT r FROM Review r WHERE r.booking.id = :bookingId")
    Optional<Review> findByBookingId(@Param("bookingId") Long bookingId);
}
