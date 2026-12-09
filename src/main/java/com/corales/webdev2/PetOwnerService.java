package com.corales.webdev2;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PetOwnerService {

    private final PetOwnerRepository ownerRepository;

    public PetOwnerService(PetOwnerRepository ownerRepository) {
        this.ownerRepository = ownerRepository;
    }

    @Transactional(readOnly = true)
    public Page<OwnerResponse> findAll(int page, int size) {
        if (page < 0) {
            throw new PetRequestValidationException("page", "Page must be zero or greater.");
        }
        if (size < 1) {
            throw new PetRequestValidationException("size", "Page size must be at least 1.");
        }
        return ownerRepository.findAll(PageRequest.of(page, Math.min(size, 100),
                Sort.by(Sort.Direction.ASC, "fullName"))).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public OwnerResponse findById(Long id) {
        return ownerRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Owner with ID " + id + " was not found."));
    }

    public OwnerResponse create(CreateOwnerRequest request) {
        return toResponse(save(new PetOwner(request.fullName(), request.email(), request.phone())));
    }

    public OwnerResponse replace(Long id, UpdateOwnerRequest request) {
        PetOwner owner = ownerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Owner with ID " + id + " was not found."));
        owner.setFullName(request.fullName());
        owner.setEmail(request.email());
        owner.setPhone(request.phone());
        return toResponse(save(owner));
    }

    public void delete(Long id) {
        PetOwner owner = ownerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Owner with ID " + id + " was not found."));
        try {
            ownerRepository.delete(owner);
            ownerRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ResourceConflictException("Owner has visit history and cannot be deleted.");
        }
    }

    private PetOwner save(PetOwner owner) {
        try {
            return ownerRepository.saveAndFlush(owner);
        } catch (DataIntegrityViolationException exception) {
            throw new ResourceConflictException("An owner with that email already exists.");
        }
    }

    private OwnerResponse toResponse(PetOwner owner) {
        return new OwnerResponse(owner.getId(), owner.getFullName(), owner.getEmail(), owner.getPhone());
    }
}
