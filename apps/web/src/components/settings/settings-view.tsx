"use client";

import { Building2, Clock, ShieldCheck } from "lucide-react";
import { useState } from "react";

import { useClinic } from "@/components/clinic-context";
import { CenteredSpinner } from "@/components/layout/server-wake-gate";
import { ErrorBox } from "@/components/ui/error-box";
import { PageHeader } from "@/components/ui/page-header";
import { Field, inputClass, primaryButton } from "@/components/ui/side-panel";
import { Spinner } from "@/components/ui/spinner";
import { Toast, useToast } from "@/components/ui/toast";
import { ApiError } from "@/lib/api/client";
import { useSettings, useUpdateSettings } from "@/lib/api/queries";
import type { ClinicSettings } from "@/lib/api/types";
import { utcOffsetLabel, zoneCity } from "@/lib/datetime";

export function SettingsView() {
  const { clinic } = useClinic();
  const settings = useSettings(clinic?.id);

  if (!clinic) return null;
  if (settings.error) return <ErrorBox error={settings.error} onRetry={() => void settings.refetch()} />;
  if (!settings.data) return <CenteredSpinner />;

  return (
    <div className="space-y-6">
      <PageHeader title="Configurações" description={`Regras da ${clinic.name}.`} />
      <div className="grid gap-4 lg:grid-cols-2">
        <CancellationCard key={`${clinic.id}-${settings.data.cancellationMinHours}`} clinicId={clinic.id} settings={settings.data} />

        <section className="rounded-2xl border border-slate-200 bg-white p-5">
          <h2 className="mb-1 flex items-center gap-2 font-semibold text-slate-900">
            <Building2 aria-hidden className="size-4 text-brand-600" /> Unidades e fusos horários
          </h2>
          <p className="mb-4 text-xs text-slate-500">
            Tudo é gravado em UTC; cada unidade exibe a agenda no próprio fuso.
          </p>
          <ul className="divide-y divide-slate-100 text-sm">
            {clinic.units.map((u) => (
              <li key={u.id} className="flex items-center justify-between py-2.5">
                <span>
                  <span className="font-medium text-slate-800">{u.name}</span>
                  <span className="block text-xs text-slate-500">
                    {u.city}/{u.state}
                  </span>
                </span>
                <span className="text-right text-xs text-slate-600">
                  {zoneCity(u.timezone)} · {utcOffsetLabel(u.timezone)}
                  <span className="block font-mono text-slate-400">{u.timezone}</span>
                </span>
              </li>
            ))}
          </ul>
        </section>

        <section className="rounded-2xl border border-slate-200 bg-white p-5 lg:col-span-2">
          <h2 className="mb-1 flex items-center gap-2 font-semibold text-slate-900">
            <ShieldCheck aria-hidden className="size-4 text-brand-600" /> Ambiente de demonstração
          </h2>
          <p className="text-sm text-slate-600">
            Este projeto não tem login, de propósito: quem abre o link cai direto na agenda. As ações ficam registradas no
            histórico em nome da usuária de demonstração <strong>Dra. Helena Silveira · Diretoria Clínica</strong>. Todos os
            dados são fictícios e são recriados automaticamente todos os dias.
          </p>
        </section>
      </div>
    </div>
  );
}

function CancellationCard({ clinicId, settings }: { clinicId: string; settings: ClinicSettings }) {
  const [hours, setHours] = useState(String(settings.cancellationMinHours));
  const update = useUpdateSettings(clinicId);
  const toast = useToast();
  const error = update.error instanceof ApiError ? update.error.fieldErrors.cancellationMinHours : undefined;

  return (
    <form
      className="space-y-4 rounded-2xl border border-slate-200 bg-white p-5"
      onSubmit={(e) => {
        e.preventDefault();
        update.mutate(Number(hours), { onSuccess: () => toast.show("Prazo de cancelamento atualizado.") });
      }}
    >
      <div>
        <h2 className="flex items-center gap-2 font-semibold text-slate-900">
          <Clock aria-hidden className="size-4 text-brand-600" /> Prazo de cancelamento
        </h2>
        <p className="text-xs text-slate-500">
          Cancelamentos com menos antecedência que isso continuam permitidos, mas ficam marcados como tardios.
        </p>
      </div>
      <Field label="Antecedência mínima (horas)" error={error}>
        <input
          type="number"
          min={0}
          max={720}
          value={hours}
          onChange={(e) => setHours(e.target.value)}
          className={inputClass}
        />
      </Field>
      {update.error && !error && <ErrorBox error={update.error} />}
      <button type="submit" disabled={update.isPending || hours === ""} className={primaryButton}>
        {update.isPending && <Spinner />} Salvar
      </button>
      <Toast message={toast.message} />
    </form>
  );
}
