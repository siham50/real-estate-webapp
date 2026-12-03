package com.realestate.backend.service;

import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class ConversationPresenceServiceTest {
    private static class MutableClock extends Clock {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return this; }
        public Instant instant() { return now; }
    }

    @Test void tracksConversationAndTabsSeparatelyAndExpiresStalePresence() {
        var clock = new MutableClock();
        var presence = new ConversationPresenceService(clock);
        String firstTab = UUID.randomUUID().toString();
        String secondTab = UUID.randomUUID().toString();
        presence.touch(7L, 2L, firstTab);
        presence.touch(7L, 2L, secondTab);
        assertTrue(presence.isPresent(7L, 2L));
        assertFalse(presence.isPresent(8L, 2L));
        assertFalse(presence.isPresent(7L, 3L));
        presence.leave(7L, 2L, firstTab);
        assertTrue(presence.isPresent(7L, 2L));
        clock.now = clock.now.plusSeconds(13);
        assertFalse(presence.isPresent(7L, 2L));
        presence.removeExpired();
        assertFalse(presence.isPresent(7L, 2L));
    }

    @Test void rejectsInvalidTabIds() {
        var presence = new ConversationPresenceService();
        assertThrows(IllegalArgumentException.class, () -> presence.touch(1L, 2L, "invalid"));
    }
}
