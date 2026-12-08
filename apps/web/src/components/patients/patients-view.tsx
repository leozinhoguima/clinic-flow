"use client";

import { Plus, Search } from "lucide-react";
import { useState } from "react";

import { useClinic } from "@/components/clinic-context";
import { PageHeader } from "@/components/ui/page-header";
import { ErrorBox } from "@/components/ui/error-box";
import { inputClass, primaryButton } from "@/components/ui/side-panel";
import { Spinner } from "@/components/ui/spinner";
import { Toast, useToast } from "@/components/ui/toast";
import { usePatients } from "@/lib/api/queries";
import { ageFrom, formatBirthDate, todayIn } from "@/lib/datetime";
import { useDebounced } from "@/lib/hooks/use-debounced";

import { PatientFormPanel } from "./patient-form-panel";

export function PatientsView({ initialQuery, openNew }: { initialQuery: string; openNew: boolean }) {
  const { clinic, unit } = useClinic();
  const [term, setTerm] = useState(initialQuery);
  const [creating, setCreating] = useState(openNew);
  const debounced = useDebounced(term);
  const { data, error, isPending, isFetching, refetch } = usePatients(clinic?.id, debounced);
  const toast = useToast();

  if (!clinic) return null;
  const today = todayIn(unit?.timezone ?? "America/Sao_Paulo");

  return (
    <div className="space-y-6">
      <PageHeader
        title="Pacientes"
        description={`Pacientes da ${clinic.name}. O CPF aparece sempre mascarado; o valor completo nunca sai da API.`}
        action={
          <button type="button" onClick={() => setCreating(true)} className={primaryButton}>
            <Plus aria-hidden className="size-4" /> Novo paciente
          </button>
        }
      />

      <label className="relative block max-w-md">
        <span className="sr-only">Buscar paciente</span>
        <Search aria-hidden className="pointer-events-none absolute top-3 left-3 size-4 text-slate-400" />
        <input
          value={term}
          onChange={(e) => setTerm(e.target.value)}
          placeholder="Buscar por nome ou parte do CPF"
          className={`${inputClass} pl-9`}
        />
        {isFetching && <Spinner className="absolute top-3 right-3 text-slate-400" />}
      </label>

      {error && <ErrorBox error={error} onRetry={() => void refetch()} />}

      <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white">
        <table className="w-full min-w-[720px] text-left text-sm">
          <thead className="bg-slate-50 text-[11px] tracking-wide text-slate-500 uppercase">
            <tr>
              <th className="px-4 py-3 font-semibold">Nome</th>
              <th className="px-4 py-3 font-semibold">CPF</th>
              <th className="px-4 py-3 font-semibold">Nascimento</th>
              <th className="px-4 py-3 font-semibold">Contato</th>
              <th className="px-4 py-3 font-semibold">Convênio</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {isPending && (
              <tr>
                <td colSpan={5} className="px-4 py-8 text-center">
                  <Spinner className="inline text-brand-600" />
                </td>
              </tr>
            )}
            {data?.map((p) => (
              <tr key={p.id} className="hover:bg-slate-50/60">
                <td className="px-4 py-3 font-medium text-slate-900">{p.name}</td>
                <td className="px-4 py-3 font-mono text-xs text-slate-600">{p.cpfMasked}</td>
                <td className="px-4 py-3 text-slate-600">
                  {formatBirthDate(p.birthDate)} <span className="text-xs text-slate-400">({ageFrom(p.birthDate, today)} anos)</span>
                </td>
                <td className="px-4 py-3 text-slate-600">
                  {p.phone ?? "—"}
                  {p.email && <span className="block text-xs text-slate-400">{p.email}</span>}
                </td>
                <td className="px-4 py-3 text-slate-600">
                  {p.insurancePlan?.name ?? "Particular"}
                  {p.insuranceMemberNumber && <span className="block text-xs text-slate-400">{p.insuranceMemberNumber}</span>}
                </td>
              </tr>
            ))}
            {data?.length === 0 && (
              <tr>
                <td colSpan={5} className="px-4 py-8 text-center text-slate-500">
                  Nenhum paciente encontrado.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
      <p className="text-xs text-slate-500">Mostrando até 30 resultados.</p>

      {creating && (
        <PatientFormPanel
          clinicId={clinic.id}
          onClose={() => setCreating(false)}
          onCreated={(p) => {
            setCreating(false);
            setTerm(p.name);
            toast.show(`Paciente ${p.name} cadastrado.`);
          }}
        />
      )}
      <Toast message={toast.message} />
    </div>
  );
}
