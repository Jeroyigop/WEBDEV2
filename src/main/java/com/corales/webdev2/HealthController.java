package com.corales.webdev2;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    private final AppUserRepository appUserRepository;

    public HealthController(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    @GetMapping("/api/health")
    public HealthResponse health() {
        appUserRepository.count();
        return new HealthResponse("UP", "database reachable");
    }

    public record HealthResponse(String status, String database) {
    }
}
