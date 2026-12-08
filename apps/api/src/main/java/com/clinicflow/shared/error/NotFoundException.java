package com.clinicflow.shared.error;

/** Recurso não existe, ou existe mas pertence a outra clínica (respondemos igual: 404). */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
