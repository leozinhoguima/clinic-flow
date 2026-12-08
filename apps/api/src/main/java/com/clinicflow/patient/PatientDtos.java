package com.clinicflow.patient;

import com.clinicflow.shared.cpf.Cpf;
import com.clinicflow.shared.cpf.ValidCpf;
import com.clinicflow.shared.web.IdName;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public final class PatientDtos {

    private PatientDtos() {
    }

    /** O CPF sai SEMPRE mascarado: o valor completo nunca chega ao navegador. */
    public record PatientResponse(UUID id, String name, String cpfMasked, LocalDate birthDate, String phone,
                                  String email, IdName insurancePlan, String insuranceMemberNumber) {
        public static PatientResponse from(Patient p) {
            IdName plan = p.getInsurancePlan() == null ? null
                    : new IdName(p.getInsurancePlan().getId(), p.getInsurancePlan().getName());
            return new PatientResponse(p.getId(), p.getName(), Cpf.mask(p.getCpf()), p.getBirthDate(),
                    p.getPhone(), p.getEmail(), plan, p.getInsuranceMemberNumber());
        }
    }

    /** Bean Validation nos componentes do record: o @Valid no controller dispara as regras. */
    public record CreatePatientRequest(
            @NotBlank(message = "Informe o nome") @Size(max = 120, message = "Nome muito longo") String name,
            @NotBlank(message = "Informe o CPF") @ValidCpf String cpf,
            @NotNull(message = "Informe a data de nascimento") @Past(message = "A data de nascimento precisa estar no passado") LocalDate birthDate,
            @Size(max = 20, message = "Telefone muito longo") String phone,
            @Email(message = "E-mail inválido") @Size(max = 120, message = "E-mail muito longo") String email,
            UUID insurancePlanId,
            @Size(max = 40, message = "Número da carteirinha muito longo") String insuranceMemberNumber) {
    }
}
