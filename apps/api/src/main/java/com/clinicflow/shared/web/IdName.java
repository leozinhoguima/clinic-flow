package com.clinicflow.shared.web;

import java.util.UUID;

/** Referência resumida a outro recurso: id + nome. */
public record IdName(UUID id, String name) {
}
