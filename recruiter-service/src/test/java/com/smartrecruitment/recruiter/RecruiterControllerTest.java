package com.smartrecruitment.recruiter;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:recruiter_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "app.security.enabled=false",
        "app.seed.enabled=false"
})
class RecruiterControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldCreateCompanyAndRecruiter() throws Exception {
        String companyJson = """
                {
                  "name": "TechNova Maroc",
                  "industry": "Software Engineering",
                  "location": "Rabat",
                  "website": "https://technova.example.com"
                }
                """;
        mockMvc.perform(post("/api/companies")
                        .header("X-User-Role", "RECRUITER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(companyJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(post("/api/companies")
                        .header("X-User-Role", "CANDIDATE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(companyJson))
                .andExpect(status().isForbidden());

        String recruiterJson = """
                {
                  "firstName": "Karim",
                  "lastName": "El Idrissi",
                  "email": "karim@technova.example.com",
                  "position": "Talent Acquisition Lead",
                  "companyId": 1
                }
                """;
        mockMvc.perform(post("/api/recruiters")
                        .header("X-User-Id", "42")
                        .header("X-User-Role", "RECRUITER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recruiterJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.company.name").value("TechNova Maroc"));

        mockMvc.perform(put("/api/companies/1").header("X-User-Id", "42").header("X-User-Role", "RECRUITER")
                .contentType(MediaType.APPLICATION_JSON).content(companyJson)).andExpect(status().isOk());
        mockMvc.perform(put("/api/companies/1").header("X-User-Id", "43").header("X-User-Role", "RECRUITER")
                .contentType(MediaType.APPLICATION_JSON).content(companyJson)).andExpect(status().isForbidden());

        mockMvc.perform(get("/api/recruiters/me").header("X-User-Id", "42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("karim@technova.example.com"));

        mockMvc.perform(get("/api/recruiters/me").header("X-User-Id", "99"))
                .andExpect(status().isNotFound());
    }
}
