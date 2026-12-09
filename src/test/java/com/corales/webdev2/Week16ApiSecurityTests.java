package com.corales.webdev2;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:week16-api-security;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false"
})
@AutoConfigureMockMvc
class Week16ApiSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PetRepository petRepository;

    @BeforeEach
    void clearPets() {
        petRepository.deleteAll();
    }

    @Test
    void anonymousReadIsRejectedWith401() throws Exception {
        mockMvc.perform(get("/api/pets"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void readerMutationWithValidCsrfIsRejectedWith403() throws Exception {
        mockMvc.perform(post("/api/pets").with(csrf()).with(user("reader").roles("READER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(validPetPayload("W16-READER")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void managerCreateWithValidCsrfReturns201AndPersists() throws Exception {
        mockMvc.perform(post("/api/pets").with(csrf()).with(user("manager").roles("MANAGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(validPetPayload("W16-MANAGER")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.microchipNumber").value("W16-MANAGER"));
    }

    @Test
    void invalidCreatePayloadReturns400WithoutPersistence() throws Exception {
        mockMvc.perform(post("/api/pets").with(csrf()).with(user("manager").roles("MANAGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"microchipNumber":"","name":"","species":"","breed":""}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray());
        org.junit.jupiter.api.Assertions.assertEquals(0, petRepository.count());
    }

    @Test
    void conflictingMissingIdReturns404() throws Exception {
        mockMvc.perform(get("/api/pets/999999").with(user("manager").roles("MANAGER")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    private String validPetPayload(String microchip) {
        return """
                {"microchipNumber":"%s","name":"Test Pet","species":"Cat","breed":"Domestic"}
                """.formatted(microchip);
    }
}
