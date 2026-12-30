package com.smartrecruitment.recruiter;

import com.smartrecruitment.recruiter.controller.CompanyProofChecker;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.mock.web.MockMultipartFile;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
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

    @MockitoBean
    CompanyProofChecker checker;

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder submission(String user, String role) {
        return submission(user, role, "%PDF-1.7 exemple");
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder submission(String user, String role, String proof) {
        String details = """
                {"name":"Atlas Tests","industry":"Logiciel","location":"Rabat","country":"Maroc",
                 "website":"https://atlas.test","registration":"RC 12345","description":"Services numériques",
                 "firstName":"Lina","lastName":"Test","position":"RH","authorized":true}
                """;
        return multipart("/api/companies/registration")
                .file(new MockMultipartFile("details", "details.json", "application/json", details.getBytes()))
                .file(new MockMultipartFile("proof", "preuve.pdf", "application/pdf", proof.getBytes()))
                .file(new MockMultipartFile("brochure", "fiche.pdf", "application/pdf", "%PDF-1.7 public".getBytes()))
                .header("X-User-Id", user).header("X-User-Role", role).header("X-User-Email", user+"@atlas.test");
    }

    @Test
    void refusesToPublishPrivateProofAsCompanyBrochure() throws Exception {
        mockMvc.perform(submission("83", "RECRUITER", "%PDF-1.7 public")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/recruiters/me").header("X-User-Id", "83")).andExpect(status().isNotFound());
    }

    @Test
    void createsOneRepresentativeAndKeepsEvidencePrivate() throws Exception {
        mockMvc.perform(submission("1", "CANDIDATE")).andExpect(status().isForbidden());
        mockMvc.perform(submission("42", "RECRUITER")).andExpect(status().isOk())
                .andExpect(jsonPath("$.company.name").value("Atlas Tests"))
                .andExpect(jsonPath("$.company.registration").doesNotExist());
        mockMvc.perform(submission("42", "RECRUITER")).andExpect(status().isConflict());
        mockMvc.perform(submission("43", "RECRUITER")).andExpect(status().isConflict());
        mockMvc.perform(get("/api/companies/1/brochure")).andExpect(status().isOk())
                .andExpect(content().string("%PDF-1.7 public"));
        mockMvc.perform(get("/api/companies/1/proof")).andExpect(status().isNotFound());
        mockMvc.perform(post("/api/recruiters").contentType(MediaType.APPLICATION_JSON)
                .content("{\"companyId\":1}")).andExpect(status().isMethodNotAllowed());
        mockMvc.perform(get("/api/recruiters/me").header("X-User-Id", "42"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value("42@atlas.test"));
        mockMvc.perform(get("/api/recruiters/me").header("X-User-Id", "99")).andExpect(status().isNotFound());
    }
}
