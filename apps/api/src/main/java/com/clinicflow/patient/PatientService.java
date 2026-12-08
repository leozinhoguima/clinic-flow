package com.clinicflow.patient;

import com.clinicflow.catalog.CatalogService;
import com.clinicflow.catalog.InsurancePlan;
import com.clinicflow.patient.PatientDtos.CreatePatientRequest;
import com.clinicflow.patient.PatientDtos.PatientResponse;
import com.clinicflow.shared.cpf.Cpf;
import com.clinicflow.shared.error.ConflictException;
import com.clinicflow.shared.error.NotFoundException;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class PatientService {

    private static final int MAX_RESULTS = 30;

    private final PatientRepository patients;
    private final CatalogService catalog;

    public PatientService(PatientRepository patients, CatalogService catalog) {
        this.patients = patients;
        this.catalog = catalog;
    }

    public List<PatientResponse> search(UUID clinicId, String term) {
        String q = term == null ? "" : term.trim();
        List<Patient> found = q.isEmpty()
                ? patients.findByClinicIdOrderByNameAsc(clinicId, Limit.of(MAX_RESULTS))
                : patients.search(clinicId, q, cpfDigitsForSearch(q), Limit.of(MAX_RESULTS));
        return found.stream().map(PatientResponse::from).toList();
    }

    public PatientResponse get(UUID clinicId, UUID patientId) {
        return PatientResponse.from(requirePatient(clinicId, patientId));
    }

    public Patient requirePatient(UUID clinicId, UUID patientId) {
        return patients.findByIdAndClinicId(patientId, clinicId)
                .orElseThrow(() -> new NotFoundException("Paciente não encontrado nesta clínica."));
    }

    @Transactional
    public PatientResponse create(UUID clinicId, CreatePatientRequest request) {
        String cpf = Cpf.digits(request.cpf());
        if (patients.existsByClinicIdAndCpf(clinicId, cpf)) {
            throw new ConflictException("Já existe um paciente com este CPF nesta clínica.");
        }
        InsurancePlan plan = catalog.findInsurancePlanOrNull(clinicId, request.insurancePlanId());
        Patient patient = new Patient(clinicId, request.name().trim(), cpf, request.birthDate(),
                blankToNull(request.phone()), blankToNull(request.email()), plan,
                plan == null ? null : blankToNull(request.insuranceMemberNumber()));
        return PatientResponse.from(patients.save(patient));
    }

    /** Só busca por CPF quando o termo tem dígitos suficientes (evita casar "1" com tudo). */
    private static String cpfDigitsForSearch(String term) {
        String digits = Cpf.digits(term);
        return digits.length() >= 3 ? digits : "";
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
