package com.corales.webdev2;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/visits")
public class VetVisitController {

    private final VetVisitService visitService;

    public VetVisitController(VetVisitService visitService) {
        this.visitService = visitService;
    }

    @GetMapping
    public Page<VetVisitResponse> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return visitService.findAll(page, size);
    }

    @PostMapping
    public ResponseEntity<VetVisitResponse> create(@Valid @RequestBody CreateVisitRequest request) {
        return ResponseEntity.status(201).body(visitService.create(request));
    }
}
