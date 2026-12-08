package com.clinicflow.shared.web;

/** Nome do cabeçalho que identifica a clínica (tenant) em cada requisição. */
public final class ClinicHeader {

    public static final String NAME = "X-Clinic-Id";

    private ClinicHeader() {
    }
}
