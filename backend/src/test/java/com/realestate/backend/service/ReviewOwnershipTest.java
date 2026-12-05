package com.realestate.backend.service;

import com.realestate.backend.entity.*;
import com.realestate.backend.entity.enums.BookingStatus;
import com.realestate.backend.repository.BookingRepository;
import com.realestate.backend.repository.ReviewRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReviewOwnershipTest {
    @Test void onlyTheVisitorCanReviewTheBookedPropertyAndOwner() {
        var reviews = mock(ReviewRepository.class);
        var bookings = mock(BookingRepository.class);
        var service = new ReviewService(reviews, bookings);
        var client = User.builder().id(1L).email("client@example.com").build();
        var owner = User.builder().id(2L).email("owner@example.com").build();
        var property = Property.builder().id(3L).owner(owner).build();
        var booking = Booking.builder().id(4L).client(client).property(property).status(BookingStatus.COMPLETED).build();
        when(bookings.findById(4L)).thenReturn(Optional.of(booking));
        when(reviews.findByBookingId(4L)).thenReturn(Optional.empty());
        when(reviews.save(any())).thenAnswer(call -> call.getArgument(0));
        var input = Review.builder().bookingId(4L).rating(5).clientId(99L).targetUserId(98L).build();
        assertThrows(AccessDeniedException.class, () -> service.createReview(input, "someone@example.com"));
        booking.setStatus(BookingStatus.PENDING);
        assertThrows(RuntimeException.class, () -> service.createReview(input, "client@example.com"));
        booking.setStatus(BookingStatus.COMPLETED);
        verify(reviews, never()).save(any());
        var result = service.createReview(input, "client@example.com");
        assertEquals(3L, result.getPropertyId());
        assertEquals(1L, result.getClient().getId());
        assertEquals(2L, result.getTargetUser().getId());
    }
}
