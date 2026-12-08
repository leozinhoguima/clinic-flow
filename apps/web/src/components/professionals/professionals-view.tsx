"use client";

import { useClinic } from "@/components/clinic-context";
import { CenteredSpinner } from "@/components/layout/server-wake-gate";
import { Avatar } from "@/components/ui/avatar";
import { ErrorBox } from "@/components/ui/error-box";
import { PageHeader } from "@/components/ui/page-header";
import { Spinner } from "@/components/ui/spinner";
import { useProfessionalSchedule, useProfessionals } from "@/lib/api/queries";
import type { Clinic, DayOfWeek, Professional } from "@/lib/api/types";
import { shortTime, utcOffsetLabel, zoneCity } from "@/lib/datetime";
import { formatPrice } from "@/lib/format";

const DAYS: { key: DayOfWeek; label: string }[] = [
  { key: "MONDAY", label: "Seg" },
  { key: "TUESDAY", label: "Ter" },
  { key: "WEDNESDAY", label: "Qua" },
  { key: "THURSDAY", label: "Qui" },
  { key: "FRIDAY", label: "Sex" },
  { key: "SATURDAY", label: "Sáb" },
  { key: "SUNDAY", label: "Dom" },
];

export function ProfessionalsView() {
  const { clinic } = useClinic();
  const { data, error, refetch } = useProfessionals(clinic?.id);

  if (!clinic) return null;
  if (error) return <ErrorBox error={error} onRetry={() => void refetch()} />;
  if (!data) return <CenteredSpinner />;

  return (
    <div className="space-y-6">
      <PageHeader
        title="Médicos & Profissionais"
        description="Jornada semanal em horário local de cada unidade. Os horários livres da agenda são calculados a partir dela."
      />
      <div className="grid gap-4 lg:grid-cols-2">
        {data.map((p) => (
          <ProfessionalRow key={p.id} clinic={clinic} professional={p} />
        ))}
      </div>
    </div>
  );
}

function ProfessionalRow({ clinic, professional: p }: { clinic: Clinic; professional: Professional }) {
  const schedule = useProfessionalSchedule(clinic.id, p.id);
  const unitById = new Map(clinic.units.map((u) => [u.id, u]));

  return (
    <article className="rounded-2xl border border-slate-200 bg-white p-5">
      <header className="flex items-start gap-3">
        <Avatar name={p.name} size="lg" />
        <div>
          <h2 className="font-semibold text-slate-900">{p.name}</h2>
          <p className="text-xs font-medium text-brand-700">{p.specialty.name}</p>
          <p className="text-xs text-slate-500">{p.registration}</p>
        </div>
      </header>

      <ul className="mt-4 flex flex-wrap gap-1.5">
        {p.services.map((s) => (
          <li key={s.id} className="rounded-lg bg-slate-100 px-2 py-1 text-xs text-slate-600">
            {s.name} · {s.durationMinutes} min · {formatPrice(s.priceCents)}
          </li>
        ))}
      </ul>

      <div className="mt-4">
        <h3 className="mb-2 text-[11px] font-semibold tracking-wide text-slate-400 uppercase">Jornada semanal</h3>
        {schedule.isPending ? (
          <Spinner className="text-brand-600" />
        ) : (
          <table className="w-full text-xs">
            <tbody className="divide-y divide-slate-100">
              {DAYS.map((d) => {
                const shifts = schedule.data?.filter((w) => w.dayOfWeek === d.key) ?? [];
                return (
                  <tr key={d.key}>
                    <th scope="row" className="w-12 py-1.5 text-left font-semibold text-slate-500">
                      {d.label}
                    </th>
                    <td className="py-1.5 text-slate-700">
                      {shifts.length === 0 ? (
                        <span className="text-slate-300">—</span>
                      ) : (
                        shifts.map((w, i) => {
                          const unit = unitById.get(w.unitId);
                          return (
                            <span key={i} className="mr-3 inline-block">
                              {shortTime(w.start)}–{shortTime(w.end)}
                              {w.breakStart && w.breakEnd && (
                                <span className="text-slate-400"> (pausa {shortTime(w.breakStart)}–{shortTime(w.breakEnd)})</span>
                              )}
                              {unit && (
                                <span className="text-slate-400">
                                  {" "}· {unit.name} ({zoneCity(unit.timezone)}, {utcOffsetLabel(unit.timezone)})
                                </span>
                              )}
                            </span>
                          );
                        })
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        )}
      </div>
    </article>
  );
}
