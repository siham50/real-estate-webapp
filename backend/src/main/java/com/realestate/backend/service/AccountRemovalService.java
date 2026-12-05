package com.realestate.backend.service;

import com.realestate.backend.entity.enums.Role;
import com.realestate.backend.repository.UserRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountRemovalService {
    private final UserRepository users;
    private final EntityManager entities;
    private final PasswordEncoder passwords;

    @Transactional
    public void remove(String email) {
        var user = users.findByEmailForUpdate(email).orElseThrow(() -> new IllegalArgumentException("Compte introuvable."));
        if ((!user.isActive() && !Boolean.TRUE.equals(user.getVoluntarilyDeactivated())) || (user.getRole() != Role.CLIENT && user.getRole() != Role.PROFESSIONAL))
            throw new IllegalArgumentException("Action non autorisée.");
        var id = user.getId();
        entities.createQuery("delete from Message m where m.sender.id = :id or m.conversation.id in (select c.id from Conversation c where c.user1.id = :id or c.user2.id = :id)")
                .setParameter("id", id).executeUpdate();
        entities.createQuery("delete from Conversation c where c.user1.id = :id or c.user2.id = :id")
                .setParameter("id", id).executeUpdate();
        entities.createQuery("delete from Favorite f where f.user.id = :id").setParameter("id", id).executeUpdate();
        entities.createQuery("delete from Notification n where n.user.id = :id").setParameter("id", id).executeUpdate();
        entities.createQuery("delete from AgencyProfile a where a.user.id = :id").setParameter("id", id).executeUpdate();
        entities.createQuery("delete from GoogleRegistration g where lower(g.email) = lower(:email) or g.subject = :subject or g.targetSubject = :subject or g.subject in :keys")
                .setParameter("email", user.getEmail())
                .setParameter("subject", user.getGoogleSubject() == null ? "removed:" + UUID.randomUUID() : user.getGoogleSubject())
                .setParameter("keys", java.util.List.of("email-change:" + id, "email-owner:" + id, "local-password:" + id, "password-reset:" + id))
                .executeUpdate();

        user.setActive(false);
        user.setVoluntarilyDeactivated(false);
        user.setPermanentlyDeleted(true);
        user.setPasswordRevision(user.revision() + 1);
        user.setPasswordNonce(null);
        user.setGoogleSubject(null);
        user.setLocalPasswordSet(false);
        user.setPassword(passwords.encode(UUID.randomUUID().toString()));
        user.setEmail("supprime-" + UUID.randomUUID() + "@invalid.example");
        user.setFirstName("Compte");
        user.setLastName("supprimé");
        user.setPhone("");
        user.setIdentityDocumentUrl(null);
        user.setIdentityDocumentUrl2(null);
        user.setProfileImageUrl(null);
        user.setBannerImageUrl(null);
        user.setBio(null);
        user.setIsIdentityVerified(false);
        users.saveAndFlush(user);
    }
}
