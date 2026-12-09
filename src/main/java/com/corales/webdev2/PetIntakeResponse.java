package com.corales.webdev2;

public record PetIntakeResponse(PetResponse pet, OwnerResponse owner, VetVisitResponse visit) {
}
