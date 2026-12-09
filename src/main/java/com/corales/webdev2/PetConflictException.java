package com.corales.webdev2;

public class PetConflictException extends ResourceConflictException {

    public PetConflictException(String message) {
        super(message);
    }
}
