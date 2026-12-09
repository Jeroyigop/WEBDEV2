package com.corales.webdev2;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class VetVisitService {

    private final VetVisitRepository visitRepository;
    private final PetRepository petRepository;
    private final PetOwnerRepository ownerRepository;

    public VetVisitService(VetVisitRepository visitRepository, PetRepository petRepository,
            PetOwnerRepository ownerRepository) {
        this.visitRepository = visitRepository;
        this.petRepository = petRepository;
        this.ownerRepository = ownerRepository;
    }

    @Transactional(readOnly = true)
    public Page<VetVisitResponse> findAll(int page, int size) {
        if (page < 0) {
            throw new PetRequestValidationException("page", "Page must be zero or greater.");
        }
        if (size < 1) {
            throw new PetRequestValidationException("size", "Page size must be at least 1.");
        }
        return visitRepository.findAllByOrderByVisitAtDesc(PageRequest.of(page, Math.min(size, 100)))
                .map(this::toResponse);
    }

    public VetVisitResponse create(CreateVisitRequest request) {
        Pet pet = petRepository.findById(request.petId())
                .orElseThrow(() -> new ResourceNotFoundException("Pet with ID " + request.petId() + " was not found."));
        PetOwner owner = ownerRepository.findById(request.ownerId())
                .orElseThrow(() -> new ResourceNotFoundException("Owner with ID " + request.ownerId() + " was not found."));
        return toResponse(visitRepository.saveAndFlush(new VetVisit(pet, owner, request.visitAt(),
                request.visitType(), request.notes(), request.fee())));
    }

    private VetVisitResponse toResponse(VetVisit visit) {
        return new VetVisitResponse(visit.getId(), visit.getPet().getId(), visit.getPet().getName(),
                visit.getOwner().getId(), visit.getOwner().getFullName(), visit.getVisitAt(),
                visit.getVisitType(), visit.getNotes(), visit.getFee());
    }
}
