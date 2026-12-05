package com.realestate.backend.controller;

import com.realestate.backend.dto.ReportDTO;
import com.realestate.backend.entity.User;
import com.realestate.backend.entity.enums.Role;
import com.realestate.backend.repository.UserRepository;
import com.realestate.backend.security.JwtService;
import com.realestate.backend.service.ReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.util.Map;
import java.util.UUID;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:profile-report-security;MODE=MySQL;DB_CLOSE_DELAY=-1", "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa", "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false"})
class ProfileReportSecurityTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired JwtService jwt;
    @MockBean ReportService reports;

    private String token(Role role) {
        var user = users.saveAndFlush(User.builder().firstName("Test").lastName("Compte").email(UUID.randomUUID() + "@example.com").phone("123456").password("password-hash").role(role).isActive(true).build());
        return jwt.generateToken(Map.of("revision", user.revision(), "uid", user.getId()), user.getEmail());
    }

    @Test void clientsAndAgenciesCanReportProfilesButOthersCannot() throws Exception {
        when(reports.createUserReport(anyLong(), anyString(), anyString())).thenReturn(new ReportDTO());
        String body = "{\"userId\":1,\"reason\":\"Motif\"}";
        mvc.perform(post("/api/reports/user").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/reports/user").header("Authorization", "Bearer " + token(Role.ADMIN)).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        mvc.perform(post("/api/reports/user").header("Authorization", "Bearer " + token(Role.CLIENT)).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated());
        mvc.perform(post("/api/reports/user").header("Authorization", "Bearer " + token(Role.PROFESSIONAL)).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated());
    }
}
