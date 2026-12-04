package com.realestate.backend.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ConversationPresenceService {
    private record Key(Long conversationId, Long userId, UUID tabId) {}
    private final ConcurrentHashMap<Key, Instant> active = new ConcurrentHashMap<>();
    private final Clock clock;

    public ConversationPresenceService() { this(Clock.systemUTC()); }
    ConversationPresenceService(Clock clock) { this.clock = clock; }

    public void touch(Long conversationId, Long userId, String tabId) {
        active.put(new Key(conversationId, userId, parseTabId(tabId)), clock.instant().plusSeconds(12));
    }

    public void leave(Long conversationId, Long userId, String tabId) {
        active.remove(new Key(conversationId, userId, parseTabId(tabId)));
    }

    public boolean isPresent(Long conversationId, Long userId) {
        Instant now = clock.instant();
        return active.entrySet().stream().anyMatch(entry -> entry.getKey().conversationId().equals(conversationId)
                && entry.getKey().userId().equals(userId) && entry.getValue().isAfter(now));
    }

    @Scheduled(fixedDelayString = "PT1M")
    public void removeExpired() {
        Instant now = clock.instant();
        active.entrySet().removeIf(entry -> !entry.getValue().isAfter(now));
    }

    private UUID parseTabId(String value) {
        try { return UUID.fromString(value); }
        catch (RuntimeException e) { throw new IllegalArgumentException("Identifiant de session invalide."); }
    }
}
