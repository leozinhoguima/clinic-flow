package com.clinicflow.shared.web;

import com.clinicflow.clinic.ClinicRepository;
import com.clinicflow.shared.error.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.UUID;

/**
 * Roda antes de todo controller em /api/** (equivale a um Guard/Middleware do Nest).
 * Garante que o X-Clinic-Id é um UUID e que a clínica existe. Se o cabeçalho
 * faltar, o próprio @RequestHeader do controller responde 400.
 *
 * <p>Isso NÃO é o isolamento em si: o isolamento está em cada query, que sempre
 * filtra por clinic_id. Aqui só damos um erro claro logo na entrada.
 */
@Component
public class ClinicHeaderInterceptor implements HandlerInterceptor {

    private final ClinicRepository clinics;

    public ClinicHeaderInterceptor(ClinicRepository clinics) {
        this.clinics = clinics;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String header = request.getHeader(ClinicHeader.NAME);
        if (header == null || header.isBlank() || "OPTIONS".equals(request.getMethod())) {
            return true;
        }
        UUID clinicId;
        try {
            clinicId = UUID.fromString(header.trim());
        } catch (IllegalArgumentException e) {
            throw new NotFoundException("Clínica não encontrada.");
        }
        if (!clinics.existsById(clinicId)) {
            throw new NotFoundException("Clínica não encontrada.");
        }
        return true;
    }
}
