"use client";

import { CalendarDays, ChevronLeft, ChevronRight, Globe, Plus } from "lucide-react";
import { useMemo, useState } from "react";

import { useClinic } from "@/components/clinic-context";
import { CenteredSpinner } from "@/components/layout/server-wake-gate";
import { ErrorBox } from "@/components/ui/error-box";
import { primaryButton } from "@/components/ui/side-panel";
import { Spinner } from "@/components/ui/spinner";
import { Toast, useToast } from "@/components/ui/toast";
import { useAgenda } from "@/lib/api/queries";
import type { AppointmentType, Clinic, Unit } from "@/lib/api/types";
import {
  addDays,
  browserTimeZone,
  formatLongDate,
  formatShortDate,
  todayIn,
  utcOffsetLabel,
  zoneCity,
} from "@/lib/datetime";
import { TONE_STYLES, TYPE_LABEL, cn } from "@/lib/format";

import { AppointmentPanel } from "./appointment-panel";
import { NewAppointmentPanel, type NewAppointmentPrefill } from "./new-appointment-panel";
import { ProfessionalCard } from "./professional-card";
import { LEGEND } from "./slot-styles";

type Panel = { kind: "new"; prefill: NewAppointmentPrefill; key: number } | { kind: "appointment"; id: string } | null;

/**
 * Só monta a agenda quando a clínica/unidade já veio da API. Assim, "hoje"
 * (que depende do relógio) nunca é calculado no prerender do servidor.
 */
export function AgendaView() {
  const { clinic, unit } = useClinic();
  if (!clinic || !unit) return null;
  return <Agenda clinic={clinic} unit={unit} />;
}

function Agenda({ clinic, unit }: { clinic: Clinic; unit: Unit }) {
  const timeZone = unit.timezone;

  // A data escolhida vale para a unidade em que foi escolhida; ao trocar de
  // unidade, voltamos para o "hoje" DELA (o fuso pode ser outro).
  const [picked, setPicked] = useState<{ unitId: string; date: string } | null>(null);
  const today = todayIn(timeZone);
  const date = picked && picked.unitId === unit.id ? picked.date : today;
  const setDate = (d: string) => setPicked({ unitId: unit.id, date: d });

  const [specialtyId, setSpecialtyId] = useState<string | null>(null);
  const [typeFilter, setTypeFilter] = useState<AppointmentType | null>(null);
  const [panel, setPanel] = useState<Panel>(null);
  const toast = useToast();

  const agenda = useAgenda(clinic.id, unit.id, date);
  const data = agenda.data;

  const specialties = useMemo(() => {
    const counts = new Map<string, { id: string; name: string; count: number }>();
    for (const p of data?.professionals ?? []) {
      const entry = counts.get(p.specialty.id) ?? { ...p.specialty, count: 0 };
      entry.count += 1;
      counts.set(p.specialty.id, entry);
    }
    return [...counts.values()].sort((a, b) => a.name.localeCompare(b.name));
  }, [data]);

  const visible = (data?.professionals ?? []).filter(
    (p) =>
      (!specialtyId || p.specialty.id === specialtyId) &&
      (!typeFilter || p.slots.some((s) => s.appointment?.type === typeFilter) || p.services.some((s) => matchesType(s.name, typeFilter))),
  );

  if (agenda.isPending) return <CenteredSpinner />;
  if (agenda.error && !data) return <ErrorBox error={agenda.error} onRetry={() => void agenda.refetch()} />;
  if (!data) return null;

  const now = new Date(data.now);
  const browserZone = browserTimeZone();
  const days = [
    { label: "Ontem", value: addDays(today, -1) },
    { label: "Hoje", value: today },
    { label: "Amanhã", value: addDays(today, 1) },
  ];

  return (
    <div className="space-y-6">
      <section className="flex flex-col gap-4 lg:flex-row lg:items-end lg:justify-between">
        <div>
          <h1 className="text-3xl font-bold tracking-tight text-slate-900 sm:text-4xl">
            Agendamento de Consultas
            <br className="hidden sm:block" /> & Procedimentos
          </h1>
          <p className="mt-2 flex flex-wrap items-center gap-x-3 gap-y-1 text-sm text-slate-600">
            <span className="first-letter:uppercase">{date === today ? "Hoje, " : ""}{formatLongDate(date)}</span>
            <span className="font-semibold text-brand-700">{data.summary.freeSlots} vagas livres</span>
            <span>
              {data.summary.professionalsOnDuty} de {data.summary.professionals} especialistas em atendimento agora
            </span>
          </p>
          <p className="mt-1 flex items-center gap-1.5 text-xs text-slate-500">
            <Globe aria-hidden className="size-3.5" />
            Horários de {zoneCity(timeZone)} ({utcOffsetLabel(timeZone)})
            {browserZone !== timeZone && ` · você está em ${zoneCity(browserZone)} (${utcOffsetLabel(browserZone)})`}
          </p>
        </div>
        <button
          type="button"
          onClick={() => setPanel({ kind: "new", prefill: {}, key: Date.now() })}
          className={cn(primaryButton, "self-start lg:self-auto")}
        >
          <Plus aria-hidden className="size-4" /> Novo agendamento
        </button>
      </section>

      <section className="flex flex-wrap items-center gap-3">
        <div className="inline-flex rounded-xl border border-slate-200 bg-white p-1">
          {days.map((d) => (
            <button
              key={d.value}
              type="button"
              onClick={() => setDate(d.value)}
              aria-pressed={date === d.value}
              className={cn(
                "rounded-lg px-3 py-1.5 text-sm font-medium transition-colors",
                date === d.value ? "bg-brand-800 text-white" : "text-slate-600 hover:bg-slate-50",
              )}
            >
              {d.label} <span className="hidden text-xs opacity-75 sm:inline">({formatShortDate(d.value)})</span>
            </button>
          ))}
        </div>
        <div className="inline-flex items-center gap-1 rounded-xl border border-slate-200 bg-white p-1">
          <button type="button" onClick={() => setDate(addDays(date, -1))} className="rounded-lg p-1.5 hover:bg-slate-50" aria-label="Dia anterior">
            <ChevronLeft className="size-4" />
          </button>
          <label className="flex items-center gap-1.5 px-1 text-sm">
            <CalendarDays aria-hidden className="size-4 text-brand-600" />
            <span className="sr-only">Escolher data</span>
            <input
              type="date"
              value={date}
              onChange={(e) => e.target.value && setDate(e.target.value)}
              className="bg-transparent text-sm font-medium outline-none"
            />
          </label>
          <button type="button" onClick={() => setDate(addDays(date, 1))} className="rounded-lg p-1.5 hover:bg-slate-50" aria-label="Próximo dia">
            <ChevronRight className="size-4" />
          </button>
        </div>
        {agenda.isFetching && <Spinner className="text-brand-600" />}
      </section>

      <section className="space-y-3 rounded-2xl border border-slate-200 bg-white p-4">
        <div className="flex flex-wrap items-center gap-2">
          <span className="mr-1 text-[11px] font-semibold tracking-wide text-slate-400 uppercase">Especialidades</span>
          <Chip active={!specialtyId} onClick={() => setSpecialtyId(null)}>
            Todas <Count n={data.professionals.length} />
          </Chip>
          {specialties.map((s) => (
            <Chip key={s.id} active={specialtyId === s.id} onClick={() => setSpecialtyId(s.id)}>
              {s.name} <Count n={s.count} />
            </Chip>
          ))}
        </div>
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex flex-wrap items-center gap-2">
            <span className="mr-1 text-[11px] font-semibold tracking-wide text-slate-400 uppercase">Tipo</span>
            <Chip active={!typeFilter} onClick={() => setTypeFilter(null)}>
              Todos
            </Chip>
            {(Object.keys(TYPE_LABEL) as AppointmentType[]).map((t) => (
              <Chip key={t} active={typeFilter === t} onClick={() => setTypeFilter(t)}>
                {TYPE_LABEL[t]}
              </Chip>
            ))}
          </div>
          <ul className="flex flex-wrap items-center gap-4 text-xs text-slate-600" aria-label="Legenda">
            {LEGEND.map((l) => (
              <li key={l.tone} className="flex items-center gap-1.5">
                <span className={cn("size-2.5 rounded-full", TONE_STYLES[l.tone].dot)} />
                {l.label}
              </li>
            ))}
          </ul>
        </div>
      </section>

      {visible.length === 0 ? (
        <p className="rounded-2xl border border-dashed border-slate-300 bg-white px-6 py-12 text-center text-sm text-slate-500">
          Nenhum profissional atende nesta unidade neste dia{specialtyId || typeFilter ? " com os filtros escolhidos" : ""}.
        </p>
      ) : (
        <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3 2xl:grid-cols-4">
          {visible.map((p) => (
            <ProfessionalCard
              key={p.id}
              professional={p}
              timeZone={timeZone}
              date={date}
              typeFilter={typeFilter}
              now={now}
              onFreeSlot={(professionalId, startsAt) =>
                setPanel({ kind: "new", prefill: { professionalId, startsAt }, key: Date.now() })
              }
              onAppointment={(id) => setPanel({ kind: "appointment", id })}
            />
          ))}
        </section>
      )}

      {panel?.kind === "new" && (
        <NewAppointmentPanel
          key={panel.key}
          clinicId={clinic.id}
          unit={unit}
          date={date}
          professionals={data.professionals}
          prefill={panel.prefill}
          onClose={() => setPanel(null)}
          onCreated={(created) => {
            setPanel({ kind: "appointment", id: created.id });
            toast.show("Agendamento criado com sucesso.");
          }}
        />
      )}
      {panel?.kind === "appointment" && (
        <AppointmentPanel
          key={panel.id}
          clinicId={clinic.id}
          appointmentId={panel.id}
          onClose={() => setPanel(null)}
          onOpen={(id) => setPanel({ kind: "appointment", id })}
          onToast={toast.show}
        />
      )}
      <Toast message={toast.message} />
    </div>
  );
}

function matchesType(serviceName: string, type: AppointmentType): boolean {
  if (type === "TELEMEDICINA") return serviceName.startsWith("Tele");
  if (type === "RETORNO") return serviceName.startsWith("Retorno");
  return !serviceName.startsWith("Tele");
}

function Chip({ active, onClick, children }: { active: boolean; onClick: () => void; children: React.ReactNode }) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-pressed={active}
      className={cn(
        "inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-sm font-medium transition-colors",
        active ? "border-brand-800 bg-brand-800 text-white" : "border-slate-200 bg-white text-slate-600 hover:bg-slate-50",
      )}
    >
      {children}
    </button>
  );
}

function Count({ n }: { n: number }) {
  return <span className="rounded-full bg-black/10 px-1.5 text-[11px] font-semibold">{n}</span>;
}
