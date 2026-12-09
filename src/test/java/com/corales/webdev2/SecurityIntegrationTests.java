package com.corales.webdev2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:week15-security;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "app.bootstrap.reader.username=week15.reader.test",
        "app.bootstrap.reader.password=reader-password-only-for-tests",
        "app.bootstrap.manager.username=week15.manager.test",
        "app.bootstrap.manager.password=manager-password-only-for-tests"
})
@AutoConfigureMockMvc
class SecurityIntegrationTests {

    private static final String READER_USERNAME = "week15.reader.test";
    private static final String READER_PASSWORD = "reader-password-only-for-tests";
    private static final String MANAGER_USERNAME = "week15.manager.test";
    private static final String MANAGER_PASSWORD = "manager-password-only-for-tests";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private PetRepository petRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void clearPets() {
        petRepository.deleteAll();
    }

    @Test
    void anonymousProtectedReadReturnsStructured401() throws Exception {
        mockMvc.perform(get("/api/pets"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void localAccountsAreStoredWithAdaptivePasswordHashes() {
        AppUser reader = userRepository.findByUsername(READER_USERNAME).orElseThrow();
        assertTrue(passwordEncoder.matches(READER_PASSWORD, reader.getPasswordHash()));
        assertTrue(reader.getPasswordHash().startsWith("$2"));
        assertEquals(AppRole.READER, reader.getRole());
    }

    @Test
    void invalidPasswordReturns401WithoutRevealingAccountDetails() throws Exception {
        SessionCsrf sessionCsrf = newSessionWithCsrf();

        mockMvc.perform(post("/api/login")
                .session(sessionCsrf.session())
                .header(sessionCsrf.token().headerName(), sessionCsrf.token().token())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", MANAGER_USERNAME)
                .param("password", "incorrect-test-password"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid username or password."));
    }

    @Test
    void loginWithoutCsrfIsRejected() throws Exception {
        SessionCsrf sessionCsrf = newSessionWithCsrf();

        mockMvc.perform(post("/api/login")
                .session(sessionCsrf.session())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", MANAGER_USERNAME)
                .param("password", MANAGER_PASSWORD))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void readerCanReadButCannotMutateWithAValidCsrfToken() throws Exception {
        MockHttpSession session = login(READER_USERNAME, READER_PASSWORD);
        mockMvc.perform(get("/api/pets").session(session))
                .andExpect(status().isOk());

        SessionCsrf sessionCsrf = csrfFor(session);
        mockMvc.perform(post("/api/pets")
                .session(session)
                .header(sessionCsrf.token().headerName(), sessionCsrf.token().token())
                .contentType(MediaType.APPLICATION_JSON)
                .content(petPayload("W15-READER-DENIED")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        assertEquals(0, petRepository.count());
    }

    @Test
    void managerMutationWithoutCsrfIsRejectedAndDoesNotPersist() throws Exception {
        MockHttpSession session = login(MANAGER_USERNAME, MANAGER_PASSWORD);

        mockMvc.perform(post("/api/pets")
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content(petPayload("W15-CSRF-MISSING")))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
        assertEquals(0, petRepository.count());
    }

    @Test
    void managerMutationWithInvalidCsrfIsRejectedAndDoesNotPersist() throws Exception {
        MockHttpSession session = login(MANAGER_USERNAME, MANAGER_PASSWORD);
        SessionCsrf sessionCsrf = csrfFor(session);

        mockMvc.perform(post("/api/pets")
                .session(session)
                .header(sessionCsrf.token().headerName(), "invalid-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(petPayload("W15-CSRF-INVALID")))
                .andExpect(status().isForbidden());
        assertEquals(0, petRepository.count());
    }

    @Test
    void managerCanCreateUpdateAndDeletePersistedRecords() throws Exception {
        MockHttpSession session = login(MANAGER_USERNAME, MANAGER_PASSWORD);
        SessionCsrf csrf = csrfFor(session);
        MvcResult created = mockMvc.perform(post("/api/pets")
                .session(session)
                .header(csrf.token().headerName(), csrf.token().token())
                .contentType(MediaType.APPLICATION_JSON)
                .content(petPayload("W15-MANAGER-ALLOWED")))
                .andExpect(status().isCreated())
                .andReturn();
        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();
        assertEquals(1, petRepository.count());

        csrf = csrfFor(session);
        mockMvc.perform(put("/api/pets/{id}", id)
                .session(session)
                .header(csrf.token().headerName(), csrf.token().token())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"microchipNumber":"W15-MANAGER-ALLOWED","name":"Updated Pet","species":"Cat","breed":"Siamese"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Pet"));
        assertEquals("Updated Pet", petRepository.findById(id).orElseThrow().getName());

        csrf = csrfFor(session);
        mockMvc.perform(delete("/api/pets/{id}", id)
                .session(session)
                .header(csrf.token().headerName(), csrf.token().token()))
                .andExpect(status().isNoContent());
        assertEquals(0, petRepository.count());

        csrf = csrfFor(session);
        mockMvc.perform(post("/api/logout")
                .session(session)
                .header(csrf.token().headerName(), csrf.token().token()))
                .andExpect(status().isNoContent());
        assertEquals(0, petRepository.count());
    }

    @Test
    void logoutInvalidatesSessionForProtectedReads() throws Exception {
        MockHttpSession session = login(MANAGER_USERNAME, MANAGER_PASSWORD);
        SessionCsrf sessionCsrf = csrfFor(session);

        mockMvc.perform(post("/api/logout")
                .session(session)
                .header(sessionCsrf.token().headerName(), sessionCsrf.token().token()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/me").session(session))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    private MockHttpSession login(String username, String password) throws Exception {
        SessionCsrf sessionCsrf = newSessionWithCsrf();
        MvcResult result = mockMvc.perform(post("/api/login")
                .session(sessionCsrf.session())
                .header(sessionCsrf.token().headerName(), sessionCsrf.token().token())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", username)
                .param("password", password))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.role").value(username.equals(READER_USERNAME) ? "READER" : "MANAGER"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        return session == null ? sessionCsrf.session() : session;
    }

    private SessionCsrf newSessionWithCsrf() throws Exception {
        return csrfFor(null);
    }

    private SessionCsrf csrfFor(MockHttpSession session) throws Exception {
        var request = get("/api/csrf");
        if (session != null) request.session(session);
        MvcResult result = mockMvc.perform(request)
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession requestSession = (MockHttpSession) result.getRequest().getSession(false);
        assertNotNull(requestSession);
        CsrfController.CsrfResponse token = objectMapper.readValue(
                result.getResponse().getContentAsString(), CsrfController.CsrfResponse.class);
        return new SessionCsrf(requestSession, token);
    }

    private String petPayload(String microchip) {
        return """
                {"microchipNumber":"%s","name":"Week Fifteen Pet","species":"Cat","breed":"Domestic"}
                """.formatted(microchip);
    }

    private record SessionCsrf(MockHttpSession session, CsrfController.CsrfResponse token) {
    }
}
