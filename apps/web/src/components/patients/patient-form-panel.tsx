"use client";

import { UserPlus } from "lucide-react";
import { useState, type FormEvent } from "react";

import { ErrorBox } from "@/components/ui/error-box";
import { Field, SidePanel, inputClass, primaryButton, secondaryButton } from "@/components/ui/side-panel";
import { Spinner } from "@/components/ui/spinner";
import { ApiError } from "@/lib/api/client";
import { useCreatePatient, useInsurancePlans } from "@/lib/api/queries";
import type { Patient } from "@/lib/api/types";
import { cn } from "@/lib/format";

/** Formata enquanto digita: 12345678909 -> 123.456.789-09 (o CPF completo só existe neste formulário). */
function maskCpfInput(value: string): string {
  const d = value.replace(/\D/g, "").slice(0, 11);
  return d
    .replace(/^(\d{3})(\d)/, "$1.$2")
    .replace(/^(\d{3})\.(\d{3})(\d)/, "$1.$2.$3")
    .replace(/\.(\d{3})(\d{1,2})$/, ".$1-$2");
}

export function PatientFormPanel({
  clinicId,
  onClose,
  onCreated,
}: {
  clinicId: string;
  onClose: () => void;
  onCreated: (patient: Patient) => void;
}) {
  const [form, setForm] = useState({
    name: "",
    cpf: "",
    birthDate: "",
    phone: "",
    email: "",
    insurancePlanId: "",
    insuranceMemberNumber: "",
  });
  const plans = useInsurancePlans(clinicId);
  const create = useCreatePatient(clinicId);
  const errors = create.error instanceof ApiError ? create.error.fieldErrors : {};
  const set = (key: keyof typeof form) => (e: { target: { value: string } }) =>
    setForm((f) => ({ ...f, [key]: key === "cpf" ? maskCpfInput(e.target.value) : e.target.value }));

  const submit = (e: FormEvent) => {
    e.preventDefault();
    create.mutate(
      {
        ...form,
        insurancePlanId: form.insurancePlanId || null,
      },
      { onSuccess: onCreated },
    );
  };

  return (
    <SidePanel
      title="Cadastrar paciente"
      subtitle="Dados fictícios: o CPF é validado pelos dígitos verificadores"
      icon={UserPlus}
      onClose={onClose}
      footer={
        <div className="flex gap-3">
          <button type="button" onClick={onClose} className={secondaryButton}>
            Cancelar
          </button>
          <button type="submit" form="patient-form" disabled={create.isPending} className={cn(primaryButton, "flex-1")}>
            {create.isPending && <Spinner />} Salvar paciente
          </button>
        </div>
      }
    >
      <form id="patient-form" onSubmit={submit} className="space-y-4">
        <Field label="Nome completo" error={errors.name}>
          <input value={form.name} onChange={set("name")} required maxLength={120} className={inputClass} />
        </Field>
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="CPF" error={errors.cpf}>
            <input value={form.cpf} onChange={set("cpf")} required inputMode="numeric" placeholder="000.000.000-00" className={inputClass} />
          </Field>
          <Field label="Nascimento" error={errors.birthDate}>
            <input type="date" value={form.birthDate} onChange={set("birthDate")} required className={inputClass} />
          </Field>
          <Field label="Telefone" error={errors.phone}>
            <input value={form.phone} onChange={set("phone")} maxLength={20} placeholder="(11) 90000-0000" className={inputClass} />
          </Field>
          <Field label="E-mail" error={errors.email}>
            <input type="email" value={form.email} onChange={set("email")} maxLength={120} className={inputClass} />
          </Field>
          <Field label="Convênio">
            <select value={form.insurancePlanId} onChange={set("insurancePlanId")} className={inputClass}>
              <option value="">Particular</option>
              {plans.data?.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.name}
                </option>
              ))}
            </select>
          </Field>
          <Field label="Nº da carteirinha" error={errors.insuranceMemberNumber}>
            <input
              value={form.insuranceMemberNumber}
              onChange={set("insuranceMemberNumber")}
              disabled={!form.insurancePlanId}
              maxLength={40}
              className={inputClass}
            />
          </Field>
        </div>
        {create.error && <ErrorBox error={create.error} />}
      </form>
    </SidePanel>
  );
}
