package com.realestate.backend.dto.mapper;

import com.realestate.backend.entity.Booking;
import com.realestate.backend.entity.Conversation;
import com.realestate.backend.entity.Property;
import com.realestate.backend.entity.Review;
import com.realestate.backend.entity.User;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UserAvatarMappingTest {
    @Test void photoIsAvailableInListingsBookingsConversationsAndReviews() {
        var user = User.builder().id(1L).firstName("Amal").profileImageUrl("/uploads/photo.jpg").build();
        var property = Property.builder().id(2L).owner(user).build();
        var booking = Booking.builder().id(3L).client(user).property(property).build();
        var conversation = Conversation.builder().user1(user).property(property).build();
        var review = Review.builder().client(user).booking(booking).build();

        assertEquals("/uploads/photo.jpg", DtoMapper.toPropertyDTO(property).getOwner().getProfileImageUrl());
        assertEquals("/uploads/photo.jpg", DtoMapper.toBookingDTO(booking).getClient().getProfileImageUrl());
        assertEquals("/uploads/photo.jpg", DtoMapper.toConversationDTO(conversation).getUser1().getProfileImageUrl());
        assertEquals("/uploads/photo.jpg", DtoMapper.toReviewDTO(review).getClient().getProfileImageUrl());
    }

    @Test void absentPhotoRemainsAbsent() {
        var user = User.builder().id(1L).firstName("Amal").build();
        assertNull(DtoMapper.toUserSummaryDTO(user).getProfileImageUrl());
    }
}
