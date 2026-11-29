package com.realestate.backend.service;

import com.realestate.backend.entity.Property;
import com.realestate.backend.repository.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PropertySearchSortTest {
    @Test void sortsByViewsOrPerPropertyRatingWithUnratedLast() {
        var properties = mock(PropertyRepository.class);
        var reviews = mock(ReviewRepository.class);
        var service = new PropertyService(properties, mock(UserRepository.class), mock(ResidenceRepository.class), mock(AgencyProfileRepository.class), reviews);
        when(properties.searchProperties(any(), any(), any(), any(), any())).thenReturn(List.of(
                Property.builder().id(1L).views(10).build(), Property.builder().id(2L).views(30).build(), Property.builder().id(3L).views(5).build()));
        var firstRating = mock(ReviewRepository.PropertyRating.class);
        when(firstRating.getPropertyId()).thenReturn(1L);
        when(firstRating.getAverageRating()).thenReturn(4.5);
        when(firstRating.getReviewCount()).thenReturn(2L);
        var secondRating = mock(ReviewRepository.PropertyRating.class);
        when(secondRating.getPropertyId()).thenReturn(3L);
        when(secondRating.getAverageRating()).thenReturn(5.0);
        when(secondRating.getReviewCount()).thenReturn(1L);
        when(reviews.summarizeByPropertyIds(anyList())).thenReturn(List.of(firstRating, secondRating));
        var byRating = service.searchProperties("Rabat", null, null, null, null, "RATING");
        assertEquals(List.of(3L, 1L, 2L), byRating.stream().map(p -> p.getId()).toList());
        assertNull(byRating.get(2).getAverageRating());
        assertEquals(0L, byRating.get(2).getReviewCount());
        assertEquals(List.of(2L, 1L, 3L), service.searchProperties("Rabat", null, null, null, null, "VIEWS").stream().map(p -> p.getId()).toList());
        verify(properties, times(2)).searchProperties(eq("Rabat"), isNull(), isNull(), isNull(), isNull());
    }

    @Test void rejectsUnknownSort() {
        var service = new PropertyService(mock(PropertyRepository.class), mock(UserRepository.class), mock(ResidenceRepository.class), mock(AgencyProfileRepository.class), mock(ReviewRepository.class));
        assertThrows(IllegalArgumentException.class, () -> service.searchProperties(null, null, null, null, null, "unknown"));
    }
}
