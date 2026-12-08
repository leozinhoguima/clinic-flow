"use client";

import { Spinner } from "@/components/ui/spinner";
import { ErrorBox } from "@/components/ui/error-box";
import { useAvailability } from "@/lib/api/queries";
import { formatTime } from "@/lib/datetime";
import { cn } from "@/lib/format";

/** Horários livres (calculados pela API) para profissional + serviço + dia. */
export function SlotPicker({
  clinicId,
  unitId,
  professionalId,
  serviceId,
  date,
  timeZone,
  value,
  onChange,
}: {
  clinicId: string;
  unitId: string;
  professionalId: string;
  serviceId: string;
  date: string;
  timeZone: string;
  value: string | null;
  onChange: (startsAt: string) => void;
}) {
  const { data, isPending, error, refetch } = useAvailability(clinicId, { professionalId, unitId, serviceId, date });

  if (!serviceId) return <p className="text-xs text-slate-500">Escolha o serviço para ver os horários.</p>;
  if (isPending) return <Spinner className="text-brand-600" />;
  if (error) return <ErrorBox error={error} onRetry={() => void refetch()} />;
  if (data.slots.length === 0) {
    return (
      <p className="rounded-xl bg-slate-50 px-3 py-3 text-xs text-slate-600">
        Nenhum horário livre neste dia para este serviço ({data.durationMinutes} min).
      </p>
    );
  }
  return (
    <div className="grid grid-cols-4 gap-1.5 sm:grid-cols-5">
      {data.slots.map((slot) => (
        <button
          key={slot.startsAt}
          type="button"
          onClick={() => onChange(slot.startsAt)}
          aria-pressed={value === slot.startsAt}
          className={cn(
            "rounded-lg border px-2 py-1.5 text-sm font-medium tabular-nums transition-colors",
            value === slot.startsAt
              ? "border-brand-700 bg-brand-700 text-white"
              : "border-slate-200 text-slate-700 hover:border-brand-400 hover:bg-brand-50",
          )}
        >
          {formatTime(slot.startsAt, timeZone)}
        </button>
      ))}
    </div>
  );
}
