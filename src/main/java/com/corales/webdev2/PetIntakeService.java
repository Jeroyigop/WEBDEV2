package com.corales.webdev2;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PetIntakeService {

    private final PetRepository petRepository;
    private final PetOwnerRepository ownerRepository;
    private final VetVisitRepository visitRepository;

    public PetIntakeService(PetRepository petRepository, PetOwnerRepository ownerRepository,
            VetVisitRepository visitRepository) {
        this.petRepository = petRepository;
        this.ownerRepository = ownerRepository;
        this.visitRepository = visitRepository;
    }

    public PetIntakeResponse register(PetIntakeRequest request) {
        try {
            Pet pet = petRepository.saveAndFlush(new Pet(request.pet().microchipNumber(),
                    request.pet().name(), request.pet().species(), request.pet().breed()));
            PetOwner owner = ownerRepository.saveAndFlush(new PetOwner(request.owner().fullName(),
                    request.owner().email(), request.owner().phone()));
            VetVisit visit = visitRepository.saveAndFlush(new VetVisit(pet, owner, request.visitAt(),
                    request.visitType(), request.notes(), request.fee()));
            return new PetIntakeResponse(
                    new PetResponse(pet.getId(), pet.getMicrochipNumber(), pet.getName(), pet.getSpecies(), pet.getBreed()),
                    new OwnerResponse(owner.getId(), owner.getFullName(), owner.getEmail(), owner.getPhone()),
                    new VetVisitResponse(visit.getId(), pet.getId(), pet.getName(), owner.getId(),
                            owner.getFullName(), visit.getVisitAt(), visit.getVisitType(), visit.getNotes(), visit.getFee()));
        } catch (DataIntegrityViolationException exception) {
            throw new ResourceConflictException("Pet intake conflicts with an existing pet or owner record.");
        }
    }
}
