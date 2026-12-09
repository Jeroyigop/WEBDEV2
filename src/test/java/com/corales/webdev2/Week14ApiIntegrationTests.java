package com.corales.webdev2;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
        "spring.datasource.url=jdbc:h2:mem:week14-pet-clinic;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false"
})
@AutoConfigureMockMvc
class Week14ApiIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private VetVisitRepository visitRepository;

    @Autowired
    private PetRepository petRepository;

    @Autowired
    private PetOwnerRepository ownerRepository;

    @BeforeEach
    void clearDomainRows() {
        visitRepository.deleteAll();
        petRepository.deleteAll();
        ownerRepository.deleteAll();
    }

    @Test
    void petsAndOwnersSupportCreateUpdateReadDeleteAndValidation() throws Exception {
        String petBody = """
                {"microchipNumber":"W14-CRUD-001","name":"Clover","species":"Rabbit","breed":"Holland Lop"}
                """;
        String petLocation = mockMvc.perform(post("/api/pets").with(csrf())
                .with(user("integration-manager").roles("MANAGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(petBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Clover"))
                .andReturn().getResponse().getHeader("Location");
        String petId = petLocation.substring(petLocation.lastIndexOf('/') + 1);

        mockMvc.perform(put("/api/pets/{id}", petId).with(csrf())
                .with(user("integration-manager").roles("MANAGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"microchipNumber":"W14-CRUD-001","name":"Clover Updated","species":"Rabbit","breed":"Mini Lop"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Clover Updated"));
        mockMvc.perform(get("/api/pets/{id}", petId).with(user("integration-manager").roles("MANAGER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.breed").value("Mini Lop"));

        String ownerLocation = mockMvc.perform(post("/api/owners").with(csrf())
                .with(user("integration-manager").roles("MANAGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"fullName":"Mika Santos","email":"mika@example.test","phone":"09170000001"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("Mika Santos"))
                .andReturn().getResponse().getHeader("Location");
        String ownerId = ownerLocation.substring(ownerLocation.lastIndexOf('/') + 1);

        mockMvc.perform(put("/api/owners/{id}", ownerId).with(csrf())
                .with(user("integration-manager").roles("MANAGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"fullName":"Mika Updated","email":"mika@example.test","phone":"09170000002"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Mika Updated"));
        mockMvc.perform(get("/api/owners?page=0&size=10").with(user("integration-manager").roles("MANAGER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].email").value("mika@example.test"));

        mockMvc.perform(post("/api/owners").with(csrf())
                .with(user("integration-manager").roles("MANAGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"fullName":"","email":"not-an-email","phone":""}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray());
        mockMvc.perform(get("/api/owners/99999").with(user("integration-manager").roles("MANAGER")))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/pets/{id}", petId).with(csrf())
                .with(user("integration-manager").roles("MANAGER")))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/owners/{id}", ownerId).with(csrf())
                .with(user("integration-manager").roles("MANAGER")))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/pets/{id}", petId).with(user("integration-manager").roles("MANAGER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void visitSelectorsUsePersistedIdsAndHistoryBlocksParentDeletion() throws Exception {
        Pet pet = petRepository.saveAndFlush(new Pet("W14-VISIT-001", "Scout", "Dog", "Beagle"));
        PetOwner owner = ownerRepository.saveAndFlush(new PetOwner("Nina Reyes", "nina@example.test", null));

        mockMvc.perform(get("/api/pets?page=0&size=10").with(user("integration-manager").roles("MANAGER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(pet.getId()));
        mockMvc.perform(get("/api/owners?page=0&size=10").with(user("integration-manager").roles("MANAGER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(owner.getId()));

        mockMvc.perform(post("/api/visits").with(csrf())
                .with(user("integration-manager").roles("MANAGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"petId":%d,"ownerId":%d,"visitAt":"2026-12-08T10:00:00","visitType":"Examination","notes":"First visit","fee":250.00}
                        """.formatted(pet.getId(), owner.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.petId").value(pet.getId()))
                .andExpect(jsonPath("$.ownerId").value(owner.getId()));

        mockMvc.perform(delete("/api/pets/{id}", pet.getId()).with(csrf())
                .with(user("integration-manager").roles("MANAGER")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("visit history")));
        mockMvc.perform(delete("/api/owners/{id}", owner.getId()).with(csrf())
                .with(user("integration-manager").roles("MANAGER")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("visit history")));
    }

    @Test
    void intakeCommitsAllThreeRecordsAndDuplicateOwnerRollsBackEarlierPetWrite() throws Exception {
        String successfulIntake = """
                {
                  "pet":{"microchipNumber":"W14-INTAKE-001","name":"Poppy","species":"Rabbit","breed":"Lionhead"},
                  "owner":{"fullName":"Rafael Lim","email":"rafael@example.test","phone":null},
                  "visitAt":"2026-12-08T11:00:00",
                  "visitType":"Initial examination",
                  "notes":"New-patient intake",
                  "fee":250.00
                }
                """;
        mockMvc.perform(post("/api/pet-intakes").with(csrf())
                .with(user("integration-manager").roles("MANAGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(successfulIntake))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pet.microchipNumber").value("W14-INTAKE-001"))
                .andExpect(jsonPath("$.owner.email").value("rafael@example.test"))
                .andExpect(jsonPath("$.visit.petId").exists())
                .andExpect(jsonPath("$.visit.ownerId").exists());
        org.junit.jupiter.api.Assertions.assertEquals(1, petRepository.count());
        org.junit.jupiter.api.Assertions.assertEquals(1, ownerRepository.count());
        org.junit.jupiter.api.Assertions.assertEquals(1, visitRepository.count());

        String duplicateEmailIntake = """
                {
                  "pet":{"microchipNumber":"W14-ROLLBACK-001","name":"Rollback","species":"Cat","breed":"Domestic"},
                  "owner":{"fullName":"Duplicate","email":"rafael@example.test","phone":null},
                  "visitAt":"2026-12-08T12:00:00",
                  "visitType":"Initial examination",
                  "notes":null,
                  "fee":0.00
                }
                """;
        mockMvc.perform(post("/api/pet-intakes").with(csrf())
                .with(user("integration-manager").roles("MANAGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(duplicateEmailIntake))
                .andExpect(status().isConflict());
        org.junit.jupiter.api.Assertions.assertFalse(petRepository.existsByMicrochipNumber("W14-ROLLBACK-001"));
        org.junit.jupiter.api.Assertions.assertEquals(1, ownerRepository.count());
        org.junit.jupiter.api.Assertions.assertEquals(1, visitRepository.count());
    }
}
