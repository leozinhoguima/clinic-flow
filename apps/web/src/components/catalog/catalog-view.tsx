"use client";

import { Clock, Shapes } from "lucide-react";

import { useClinic } from "@/components/clinic-context";
import { CenteredSpinner } from "@/components/layout/server-wake-gate";
import { ErrorBox } from "@/components/ui/error-box";
import { PageHeader } from "@/components/ui/page-header";
import { useProfessionals, useServices, useSpecialties } from "@/lib/api/queries";
import { formatPrice } from "@/lib/format";

export function CatalogView() {
  const { clinic } = useClinic();
  const specialties = useSpecialties(clinic?.id);
  const services = useServices(clinic?.id);
  const professionals = useProfessionals(clinic?.id);

  if (!clinic) return null;
  const error = specialties.error ?? services.error;
  if (error) return <ErrorBox error={error} onRetry={() => void Promise.all([specialties.refetch(), services.refetch()])} />;
  if (!specialties.data || !services.data) return <CenteredSpinner />;

  return (
    <div className="space-y-6">
      <PageHeader
        title="Especialidades & Serviços"
        description="Procedimentos oferecidos, com duração (usada no cálculo dos horários livres) e preço."
      />
      <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
        {specialties.data.map((sp) => {
          const list = services.data.filter((s) => s.specialty.id === sp.id);
          const pros = professionals.data?.filter((p) => p.specialty.id === sp.id) ?? [];
          return (
            <article key={sp.id} className="rounded-2xl border border-slate-200 bg-white p-5">
              <header className="mb-4 flex items-start gap-3">
                <span className="inline-flex size-10 items-center justify-center rounded-xl bg-brand-50 text-brand-700">
                  <Shapes aria-hidden className="size-5" />
                </span>
                <div>
                  <h2 className="font-semibold text-slate-900">{sp.name}</h2>
                  <p className="text-xs text-slate-500">
                    {pros.length} {pros.length === 1 ? "profissional" : "profissionais"}
                    {pros.length > 0 && `: ${pros.map((p) => p.name).join(", ")}`}
                  </p>
                </div>
              </header>
              <ul className="divide-y divide-slate-100">
                {list.map((s) => (
                  <li key={s.id} className="flex items-center justify-between gap-3 py-2.5 text-sm">
                    <span className="text-slate-800">{s.name}</span>
                    <span className="flex shrink-0 items-center gap-3 text-slate-500">
                      <span className="inline-flex items-center gap-1 text-xs">
                        <Clock aria-hidden className="size-3.5" /> {s.durationMinutes} min
                      </span>
                      <span className="w-20 text-right font-semibold text-slate-800">{formatPrice(s.priceCents)}</span>
                    </span>
                  </li>
                ))}
              </ul>
            </article>
          );
        })}
      </div>
    </div>
  );
}
