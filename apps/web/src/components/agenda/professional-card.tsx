"use client";

import { Ban, DoorOpen, Lock, Video } from "lucide-react";

import { Avatar } from "@/components/ui/avatar";
import type { AgendaProfessional, AgendaSlot, AppointmentType } from "@/lib/api/types";
import { formatShortDate, formatTime } from "@/lib/datetime";
import { STATUS_LABEL, TYPE_LABEL, cn, formatPrice } from "@/lib/format";

import { TONE_STYLES, toneOfSlot } from "./slot-styles";

interface Props {
  professional: AgendaProfessional;
  timeZone: string;
  date: string;
  typeFilter: AppointmentType | null;
  now: Date;
  /** freeMinutes = tamanho do espaço livre contínuo a partir do horário clicado. */
  onFreeSlot: (professionalId: string, startsAt: string, freeMinutes: number) => void;
  onAppointment: (appointmentId: string) => void;
}

export function ProfessionalCard({ professional: p, timeZone, date, typeFilter, now, onFreeSlot, onAppointment }: Props) {
  const current = p.slots.find((s) => s.appointment?.status === "EM_ATENDIMENTO");
  const next = p.slots.find(
    (s) => s.appointment && new Date(s.startsAt) > now && ["AGENDADO", "CONFIRMADO"].includes(s.appointment.status),
  );

  return (
    <article className="flex flex-col rounded-2xl border border-slate-200 bg-white shadow-xs">
      <header className="flex items-start gap-3 p-4 pb-3">
        <Avatar name={p.name} size="lg" online={p.onDuty} />
        <div className="min-w-0">
          <h3 className="truncate text-base leading-tight font-semibold text-slate-900">{p.name}</h3>
          <p className="truncate text-xs font-medium text-brand-700">{p.specialty.name}</p>
          <p className="text-xs text-slate-500">{p.registration}</p>
        </div>
      </header>

      <div className="flex flex-wrap items-center gap-2 px-4 pb-3 text-xs">
        {p.room && (
          <span className="inline-flex items-center gap-1 rounded-lg bg-slate-100 px-2 py-1 text-slate-600">
            <DoorOpen aria-hidden className="size-3.5" /> {p.room.name}
          </span>
        )}
        {current ? (
          <span className="inline-flex items-center gap-1.5 rounded-lg bg-brand-50 px-2 py-1 font-semibold text-brand-700">
            <span className="animate-pulse-soft size-1.5 rounded-full bg-brand-500" /> Em atendimento
          </span>
        ) : next ? (
          <span className="rounded-lg bg-amber-50 px-2 py-1 font-medium text-amber-800">
            Próx. paciente {formatTime(next.startsAt, timeZone)}
          </span>
        ) : null}
      </div>

      <section className="border-t border-slate-100 px-4 py-3">
        <h4 className="mb-2 text-[11px] font-semibold tracking-wide text-slate-400 uppercase">Serviços oferecidos</h4>
        <ul className="space-y-1.5">
          {p.services.map((s) => (
            <li key={s.id} className="flex items-baseline justify-between gap-2 text-xs">
              <span className="text-slate-700">{s.name}</span>
              <span className="shrink-0 text-slate-500">
                <span className="font-medium text-slate-700">{formatPrice(s.priceCents)}</span> / {s.durationMinutes} min
              </span>
            </li>
          ))}
        </ul>
      </section>

      <section className="flex-1 border-t border-slate-100 px-4 py-3">
        <div className="mb-2 flex items-baseline justify-between">
          <h4 className="text-[11px] font-semibold tracking-wide text-slate-400 uppercase">
            Horários ({formatShortDate(date)})
          </h4>
          <span className="text-xs font-semibold text-brand-600">
            {p.freeSlots} {p.freeSlots === 1 ? "livre" : "livres"}
          </span>
        </div>
        {p.slots.length === 0 ? (
          <p className="rounded-xl bg-slate-50 px-3 py-4 text-center text-xs text-slate-500">Sem jornada neste dia.</p>
        ) : (
          <ul className="grid grid-cols-2 gap-2">
            {p.slots.map((slot, index) => (
              <li key={`${slot.kind}-${slot.startsAt}`}>
                <SlotBlock
                  slot={slot}
                  timeZone={timeZone}
                  dimmed={Boolean(typeFilter && slot.appointment && slot.appointment.type !== typeFilter)}
                  onClick={() => {
                    if (slot.kind === "FREE") onFreeSlot(p.id, slot.startsAt, freeRunMinutes(p.slots, index));
                    if (slot.appointment) onAppointment(slot.appointment.id);
                  }}
                />
              </li>
            ))}
          </ul>
        )}
      </section>
    </article>
  );
}

/** A grade corta o tempo livre em blocos de até 30 min; aqui somamos os blocos livres seguidos. */
function freeRunMinutes(slots: AgendaSlot[], from: number): number {
  let end = slots[from].endsAt;
  for (let i = from + 1; i < slots.length && slots[i].kind === "FREE" && slots[i].startsAt === end; i++) {
    end = slots[i].endsAt;
  }
  return Math.round((new Date(end).getTime() - new Date(slots[from].startsAt).getTime()) / 60000);
}

function SlotBlock({
  slot,
  timeZone,
  dimmed,
  onClick,
}: {
  slot: AgendaSlot;
  timeZone: string;
  dimmed: boolean;
  onClick: () => void;
}) {
  const tone = toneOfSlot(slot);
  const minutes = Math.round((new Date(slot.endsAt).getTime() - new Date(slot.startsAt).getTime()) / 60000);
  const clickable = slot.kind === "FREE" || slot.kind === "APPOINTMENT";
  const a = slot.appointment;

  let title: string;
  let subtitle: string;
  if (a) {
    title = a.patient.name.split(" ")[0];
    subtitle = a.status === "NAO_COMPARECEU" ? "Faltou" : a.status === "CONCLUIDO" ? "Concluído" : TYPE_LABEL[a.type];
  } else if (slot.kind === "FREE") {
    title = "Livre";
    subtitle = `${minutes} min`;
  } else if (slot.kind === "PAST") {
    title = "Encerrado";
    subtitle = `${minutes} min`;
  } else {
    title = slot.label ?? (slot.kind === "BREAK" ? "Intervalo" : "Bloqueado");
    subtitle = `${minutes} min`;
  }

  return (
    <button
      type="button"
      disabled={!clickable}
      onClick={onClick}
      title={a ? `${a.patient.name} · ${a.service.name} · ${STATUS_LABEL[a.status]}` : undefined}
      className={cn(
        "flex w-full flex-col items-start rounded-xl border px-2.5 py-2 text-left transition-colors disabled:cursor-default",
        TONE_STYLES[tone].block,
        dimmed && "opacity-35",
      )}
    >
      <span className="flex w-full items-center justify-between text-sm font-semibold tabular-nums">
        {formatTime(slot.startsAt, timeZone)}
        {a?.type === "TELEMEDICINA" && <Video aria-label="Telemedicina" className="size-3.5" />}
        {slot.kind === "BLOCKED" && <Lock aria-hidden className="size-3.5" />}
        {a?.status === "NAO_COMPARECEU" && <Ban aria-hidden className="size-3.5 text-red-500" />}
      </span>
      <span className="w-full truncate text-[11px] opacity-90">
        {title} · {subtitle}
      </span>
    </button>
  );
}
