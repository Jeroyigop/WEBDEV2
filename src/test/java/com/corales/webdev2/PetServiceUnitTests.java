package com.corales.webdev2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class PetServiceUnitTests {

    @Mock
    private PetRepository petRepository;

    @Test
    void createRejectsDuplicateMicrochipBeforeSave() {
        PetService service = new PetService(petRepository);
        CreatePetRequest request = new CreatePetRequest("W16-DUPLICATE", "Nova", "Cat", "Domestic");
        when(petRepository.existsByMicrochipNumber("W16-DUPLICATE")).thenReturn(true);

        ResourceConflictException exception = assertThrows(ResourceConflictException.class,
                () -> service.create(request));

        assertEquals("A pet with that microchip number already exists.", exception.getMessage());
        verify(petRepository, never()).saveAndFlush(org.mockito.ArgumentMatchers.any(Pet.class));
    }

    @Test
    void replaceReturnsNotFoundForMissingPetId() {
        PetService service = new PetService(petRepository);
        UpdatePetRequest request = new UpdatePetRequest("W16-MISSING", "Missing", "Dog", "Beagle");
        when(petRepository.findById(999L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> service.replace(999L, request));

        assertEquals("Pet with ID 999 was not found.", exception.getMessage());
        verify(petRepository, never()).saveAndFlush(org.mockito.ArgumentMatchers.any(Pet.class));
    }

    @Test
    void deleteTranslatesVisitHistoryConstraintToConflict() {
        PetService service = new PetService(petRepository);
        Pet pet = new Pet("W16-VISIT", "Scout", "Dog", "Beagle");
        when(petRepository.findById(42L)).thenReturn(Optional.of(pet));
        org.mockito.Mockito.doThrow(new DataIntegrityViolationException("foreign key"))
                .when(petRepository).flush();

        ResourceConflictException exception = assertThrows(ResourceConflictException.class,
                () -> service.delete(42L));

        assertEquals("Pet has visit history and cannot be deleted.", exception.getMessage());
        verify(petRepository).delete(pet);
    }
}
