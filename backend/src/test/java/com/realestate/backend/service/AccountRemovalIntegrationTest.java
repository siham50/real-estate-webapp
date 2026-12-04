package com.realestate.backend.service;

import com.realestate.backend.entity.*;
import com.realestate.backend.entity.enums.*;
import com.realestate.backend.repository.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@DataJpaTest(properties = {"spring.datasource.url=jdbc:h2:mem:accountremoval;MODE=MySQL;DB_CLOSE_DELAY=-1", "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa", "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(AccountRemovalService.class)
class AccountRemovalIntegrationTest {
    @Autowired AccountRemovalService removal;
    @Autowired UserRepository users;
    @Autowired ConversationRepository conversations;
    @Autowired MessageRepository messages;
    @Autowired PropertyRepository properties;
    @Autowired EntityManager entities;
    @MockBean PasswordEncoder passwords;

    @Test void removesConversationsAndAnonymizesAccountWhileHidingListings() {
        when(passwords.encode(anyString())).thenReturn("unusable-hash");
        var owner = users.save(User.builder().firstName("Alice").lastName("Test").email("owner@example.com").phone("123").password("hash").role(Role.PROFESSIONAL).googleSubject("google-owner").build());
        var other = users.save(User.builder().firstName("Bob").lastName("Test").email("other@example.com").phone("456").password("hash").role(Role.CLIENT).build());
        var listing = properties.save(Property.builder().owner(owner).title("Bien").type(PropertyType.APARTMENT).purpose(PropertyPurpose.SALE).price(BigDecimal.TEN).surfaceArea(50.0).address("Adresse").city("Rabat").verificationStatus(VerificationStatus.VERIFIED).build());
        var conversation = conversations.save(Conversation.builder().user1(owner).user2(other).property(listing).build());
        messages.save(Message.builder().conversation(conversation).sender(owner).content("Bonjour").build());
        messages.save(Message.builder().conversation(conversation).sender(other).content("Réponse").build());
        entities.flush();
        Long ownerId = owner.getId();

        removal.remove(owner.getEmail());
        entities.flush(); entities.clear();

        var deleted = users.findById(ownerId).orElseThrow();
        assertFalse(deleted.isActive());
        assertTrue(deleted.getPermanentlyDeleted());
        assertNull(deleted.getGoogleSubject());
        assertEquals("Compte", deleted.getFirstName());
        assertFalse(users.existsByEmailIgnoreCase("owner@example.com"));
        assertTrue(conversations.findByUserId(other.getId()).isEmpty());
        assertEquals(0, messages.count());
        assertTrue(properties.searchProperties(null, null, null, null, null).isEmpty());
        assertTrue(users.findById(other.getId()).orElseThrow().isActive());
    }
}
