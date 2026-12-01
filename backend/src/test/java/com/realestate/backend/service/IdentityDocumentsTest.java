package com.realestate.backend.service;

import com.realestate.backend.entity.User;
import com.realestate.backend.entity.enums.Role;
import com.realestate.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = {"spring.datasource.url=jdbc:h2:mem:identity-docs;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
        "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(UserService.class)
class IdentityDocumentsTest {
    @Autowired UserRepository users;
    @Autowired UserService service;

    @Test void addsASecondDocumentForAnExistingClientAndEnforcesOwnership() {
        var user = users.saveAndFlush(User.builder().firstName("A").lastName("B").phone("123")
                .email("client@example.test").password("x").role(Role.CLIENT)
                .identityDocumentUrl("/uploads/ancien.jpg").build());
        var other = users.saveAndFlush(User.builder().firstName("C").lastName("D").phone("456")
                .email("autre@example.test").password("x").role(Role.CLIENT).build());
        var saved = service.updateIdentityDocuments(user.getId(), user.getEmail(),
                List.of("/uploads/ancien.jpg", "/uploads/second.pdf"));
        assertEquals("/uploads/ancien.jpg", saved.getIdentityDocumentUrl());
        assertEquals("/uploads/second.pdf", service.getUserById(user.getId()).getIdentityDocumentUrl2());
        assertThrows(IllegalArgumentException.class, () -> service.updateIdentityDocuments(user.getId(), user.getEmail(),
                List.of("one", "two", "three")));
        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> service.updateIdentityDocuments(user.getId(), other.getEmail(), List.of("autre")));
        assertEquals("/uploads/second.pdf", service.getUserById(user.getId()).getIdentityDocumentUrl2());
    }
}
