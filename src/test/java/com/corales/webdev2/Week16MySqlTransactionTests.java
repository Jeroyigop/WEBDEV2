package com.corales.webdev2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.datasource.url=${W16_MYSQL_URL:}",
        "spring.datasource.username=${W16_MYSQL_USERNAME:}",
        "spring.datasource.password=${W16_MYSQL_PASSWORD:}",
        "spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.jpa.show-sql=false"
})
@EnabledIfEnvironmentVariable(named = "W16_MYSQL_URL", matches = ".*week16.*")
class Week16MySqlTransactionTests {

    @Autowired
    private PetIntakeService intakeService;

    @Autowired
    private PetRepository petRepository;

    @Autowired
    private PetOwnerRepository ownerRepository;

    @Autowired
    private VetVisitRepository visitRepository;

    @BeforeEach
    void clearAndRequireDisposableDatabase() {
        String url = System.getenv("W16_MYSQL_URL");
        if (url == null || !url.toLowerCase().contains("week16")) {
            throw new IllegalStateException("Week 16 MySQL tests require an explicitly named disposable database.");
        }
        visitRepository.deleteAll();
        petRepository.deleteAll();
        ownerRepository.deleteAll();
    }

    @Test
    void successfulIntakeCommitsPetOwnerAndVisitInMySql() {
        PetIntakeResponse response = intakeService.register(successfulIntake("W16-MYSQL-COMMIT"));

        assertEquals(1, petRepository.count());
        assertEquals(1, ownerRepository.count());
        assertEquals(1, visitRepository.count());
        assertEquals("W16-MYSQL-COMMIT", response.pet().microchipNumber());
    }

    @Test
    void postWriteDuplicateOwnerFailureRollsBackEarlierMySqlWrites() {
        intakeService.register(successfulIntake("W16-MYSQL-BASE"));

        PetIntakeRequest duplicateOwnerIntake = new PetIntakeRequest(
                new CreatePetRequest("W16-MYSQL-ROLLBACK", "Rollback Pet", "Cat", "Domestic"),
                new CreateOwnerRequest("Duplicate Owner", "w16-mysql-base@example.test", null),
                LocalDateTime.of(2026, 12, 9, 11, 30),
                "Initial examination",
                "Must roll back the earlier pet write",
                new BigDecimal("275.00"));
        assertThrows(ResourceConflictException.class,
                () -> intakeService.register(duplicateOwnerIntake));

        assertFalse(petRepository.existsByMicrochipNumber("W16-MYSQL-ROLLBACK"));
        assertEquals(1, petRepository.count());
        assertEquals(1, ownerRepository.count());
        assertEquals(1, visitRepository.count());
    }

    private PetIntakeRequest successfulIntake(String microchip) {
        return new PetIntakeRequest(
                new CreatePetRequest(microchip, "Week 16 Pet", "Cat", "Domestic"),
                new CreateOwnerRequest("Week 16 Owner", microchip.toLowerCase() + "@example.test", null),
                LocalDateTime.of(2026, 12, 9, 10, 30),
                "Initial examination",
                "Week 16 transaction evidence",
                new BigDecimal("250.00"));
    }
}
