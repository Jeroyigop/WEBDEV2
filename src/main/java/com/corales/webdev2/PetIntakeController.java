package com.corales.webdev2;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/pet-intakes")
public class PetIntakeController {

    private final PetIntakeService intakeService;

    public PetIntakeController(PetIntakeService intakeService) {
        this.intakeService = intakeService;
    }

    @PostMapping
    public ResponseEntity<PetIntakeResponse> register(@Valid @RequestBody PetIntakeRequest request) {
        return ResponseEntity.status(201).body(intakeService.register(request));
    }
}
