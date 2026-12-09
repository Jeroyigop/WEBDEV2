package com.corales.webdev2.catalog.exception;

public class CatalogRequestValidationException extends RuntimeException {

    private final String field;

    public CatalogRequestValidationException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
