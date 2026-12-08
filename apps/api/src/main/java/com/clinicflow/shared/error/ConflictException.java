package com.clinicflow.shared.error;

/** Conflito com o estado atual dos dados, ex.: horário já ocupado (HTTP 409). */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
