"use client";

import { CircleCheck, Search, UserRound } from "lucide-react";
import { useState } from "react";

import { inputClass } from "@/components/ui/side-panel";
import { Spinner } from "@/components/ui/spinner";
import { usePatients } from "@/lib/api/queries";
import type { Patient } from "@/lib/api/types";
import { useDebounced } from "@/lib/hooks/use-debounced";

/** Busca de paciente por nome ou CPF, com seleção. CPF sempre mascarado. */
export function PatientPicker({
  clinicId,
  value,
  onChange,
}: {
  clinicId: string;
  value: Patient | null;
  onChange: (patient: Patient | null) => void;
}) {
  const [term, setTerm] = useState("");
  const debounced = useDebounced(term);
  const { data, isFetching } = usePatients(clinicId, debounced);

  if (value) {
    return (
      <div className="flex items-center gap-3 rounded-xl border border-brand-200 bg-brand-50/60 px-3 py-2.5">
        <UserRound aria-hidden className="size-4 text-brand-700" />
        <div className="min-w-0 flex-1 text-sm">
          <p className="truncate font-semibold text-slate-900">{value.name}</p>
          <p className="text-xs text-slate-600">
            CPF {value.cpfMasked}
            {value.insurancePlan ? ` · ${value.insurancePlan.name}` : " · Particular"}
          </p>
        </div>
        <CircleCheck aria-hidden className="size-4 text-brand-600" />
        <button type="button" onClick={() => onChange(null)} className="text-xs font-semibold text-brand-700 underline">
          Trocar
        </button>
      </div>
    );
  }

  return (
    <div className="space-y-2">
      <label className="relative block">
        <span className="sr-only">Buscar paciente</span>
        <Search aria-hidden className="pointer-events-none absolute top-3 left-3 size-4 text-slate-400" />
        <input
          value={term}
          onChange={(e) => setTerm(e.target.value)}
          placeholder="Nome ou CPF do paciente"
          className={`${inputClass} pl-9`}
        />
        {isFetching && <Spinner className="absolute top-3 right-3 text-slate-400" />}
      </label>
      <ul className="max-h-48 divide-y divide-slate-100 overflow-y-auto rounded-xl border border-slate-200">
        {(data ?? []).slice(0, 8).map((p) => (
          <li key={p.id}>
            <button
              type="button"
              onClick={() => onChange(p)}
              className="flex w-full items-center justify-between gap-2 px-3 py-2 text-left text-sm hover:bg-brand-50"
            >
              <span className="truncate font-medium text-slate-800">{p.name}</span>
              <span className="shrink-0 font-mono text-xs text-slate-500">{p.cpfMasked}</span>
            </button>
          </li>
        ))}
        {data?.length === 0 && <li className="px-3 py-3 text-center text-xs text-slate-500">Nenhum paciente encontrado.</li>}
      </ul>
    </div>
  );
}
