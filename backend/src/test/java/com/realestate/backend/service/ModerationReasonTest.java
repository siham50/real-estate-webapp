package com.realestate.backend.service;

import com.realestate.backend.repository.*;
import com.realestate.backend.entity.ModerationAction;
import com.realestate.backend.entity.Property;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ModerationReasonTest {
    @Test void rejectsEmptyReasonBeforeChangingListingOrUser() {
        var users = mock(UserRepository.class);
        var properties = mock(PropertyRepository.class);
        var audit = mock(ModerationActionRepository.class);
        var service = new AdminService(users, properties, mock(ResidenceRepository.class), mock(BookingRepository.class),
                mock(ReportRepository.class), mock(AgencyProfileRepository.class), mock(NotificationService.class), audit);
        assertThrows(IllegalArgumentException.class, () -> service.moderateListing("property", 1L, "hide", "  ", "admin@example.com"));
        assertThrows(IllegalArgumentException.class, () -> service.changeUserStatus(1L, false, null, "admin@example.com"));
        verifyNoInteractions(properties, users, audit);
    }

    @Test void storesListingNameAndReasonBeforeDeletion() {
        var properties = mock(PropertyRepository.class);
        var audit = mock(ModerationActionRepository.class);
        var property = Property.builder().id(9L).title("Appartement central").build();
        when(properties.findById(9L)).thenReturn(Optional.of(property));
        var service = new AdminService(mock(UserRepository.class), properties, mock(ResidenceRepository.class), mock(BookingRepository.class),
                mock(ReportRepository.class), mock(AgencyProfileRepository.class), mock(NotificationService.class), audit);
        service.moderateListing("property", 9L, "delete", "  Annonce trompeuse  ", "admin@example.com");
        var captured = ArgumentCaptor.forClass(ModerationAction.class);
        verify(audit).save(captured.capture());
        assertEquals("Appartement central", captured.getValue().getTargetName());
        assertEquals("Annonce trompeuse", captured.getValue().getReason());
        assertEquals("DELETE", captured.getValue().getAction());
        verify(properties).delete(property);
    }
}
