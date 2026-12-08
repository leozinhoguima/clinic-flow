"use client";

import {
  Ban,
  CalendarClock,
  Check,
  CircleCheck,
  ClipboardList,
  History,
  Play,
  Repeat,
  TriangleAlert,
  UserX,
} from "lucide-react";
import { useState } from "react";

import { useClinic } from "@/components/clinic-context";
import { ErrorBox } from "@/components/ui/error-box";
import { Field, SidePanel, inputClass, primaryButton, secondaryButton } from "@/components/ui/side-panel";
import { Spinner } from "@/components/ui/spinner";
import { ApiError } from "@/lib/api/client";
import {
  useAppointment,
  useAppointmentHistory,
  useCancelAppointment,
  useRescheduleAppointment,
  useStatusAction,
  type StatusAction,
} from "@/lib/api/queries";
import type { Appointment, AppointmentStatus } from "@/lib/api/types";
import {
  browserTimeZone,
  formatDateTime,
  formatTime,
  inOtherZone,
  localDateOf,
  zoneCity,
} from "@/lib/datetime";
import { STATUS_LABEL, TONE_STYLES, TYPE_LABEL, cn, formatPrice, toneOfStatus } from "@/lib/format";

import { SlotPicker } from "./slot-picker";

const ACTIONS: { status: AppointmentStatus; action: StatusAction; label: string; icon: typeof Check }[] = [
  { status: "CONFIRMADO", action: "confirm", label: "Confirmar presença", icon: Check },
  { status: "EM_ATENDIMENTO", action: "start", label: "Iniciar atendimento", icon: Play },
  { status: "CONCLUIDO", action: "complete", label: "Concluir atendimento", icon: CircleCheck },
  { status: "NAO_COMPARECEU", action: "no-show", label: "Registrar falta", icon: UserX },
];

type Mode = "view" | "cancel" | "reschedule";

export function AppointmentPanel({
  clinicId,
  appointmentId,
  onClose,
  onOpen,
  onToast,
}: {
  clinicId: string;
  appointmentId: string;
  onClose: () => void;
  onOpen: (id: string) => void;
  onToast: (message: string) => void;
}) {
  const { data: a, isPending, error, refetch } = useAppointment(clinicId, appointmentId);
  const [mode, setMode] = useState<Mode>("view");

  return (
    <SidePanel
      title="Detalhes do agendamento"
      subtitle={a ? `${a.service.name} · ${TYPE_LABEL[a.type]}` : undefined}
      icon={ClipboardList}
      onClose={onClose}
    >
      {isPending && <Spinner className="text-brand-600" />}
      {error && <ErrorBox error={error} onRetry={() => void refetch()} />}
      {a && (
        <>
          <Summary a={a} onOpen={onOpen} />
          {mode === "view" && <Actions a={a} clinicId={clinicId} onMode={setMode} onToast={onToast} />}
          {mode === "cancel" && (
            <CancelForm a={a} clinicId={clinicId} onBack={() => setMode("view")} onDone={(msg) => { setMode("view"); onToast(msg); }} />
          )}
          {mode === "reschedule" && (
            <RescheduleForm
              a={a}
              clinicId={clinicId}
              onBack={() => setMode("view")}
              onDone={(created) => {
                onToast(`Reagendado para ${formatDateTime(created.startsAt, created.timezone)}.`);
                onOpen(created.id);
              }}
            />
          )}
          <Timeline clinicId={clinicId} a={a} />
        </>
      )}
    </SidePanel>
  );
}

function Summary({ a, onOpen }: { a: Appointment; onOpen: (id: string) => void }) {
  const tone = toneOfStatus(a.status);
  const browserZone = browserTimeZone();
  const elsewhere = inOtherZone(a.startsAt, a.timezone, browserZone);

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center gap-2">
        <span className={cn("rounded-lg px-2.5 py-1 text-xs font-semibold ring-1", TONE_STYLES[tone].badge)}>
          {STATUS_LABEL[a.status]}
        </span>
        {a.lateCancellation && (
          <span className="inline-flex items-center gap-1 rounded-lg bg-red-50 px-2.5 py-1 text-xs font-semibold text-red-700 ring-1 ring-red-200">
            <TriangleAlert aria-hidden className="size-3.5" /> Cancelamento tardio
          </span>
        )}
      </div>

      <dl className="grid grid-cols-2 gap-x-4 gap-y-3 rounded-2xl border border-slate-200 p-4 text-sm">
        <Item label="Paciente" wide>
          <span className="font-semibold">{a.patient.name}</span>
          <span className="block font-mono text-xs text-slate-500">CPF {a.patient.cpfMasked}</span>
        </Item>
        <Item label="Horário (unidade)" wide>
          <span className="font-semibold">
            {formatDateTime(a.startsAt, a.timezone)} – {formatTime(a.endsAt, a.timezone)}
          </span>
          <span className="block text-xs text-slate-500">
            Fuso de {zoneCity(a.timezone)}
            {elsewhere &&
              ` · no seu fuso (${zoneCity(browserZone)}): ${elsewhere.time}${
                elsewhere.dayShift !== 0 ? ` (${elsewhere.dayShift > 0 ? "dia seguinte" : "dia anterior"})` : ""
              }`}
          </span>
        </Item>
        <Item label="Profissional">{a.professional.name}</Item>
        <Item label="Sala">{a.room?.name ?? (a.type === "TELEMEDICINA" ? "Online" : "—")}</Item>
        <Item label="Serviço">
          {a.service.name}
          <span className="block text-xs text-slate-500">
            {formatPrice(a.service.priceCents)} · {a.service.durationMinutes} min
          </span>
        </Item>
        <Item label="Convênio">{a.insurancePlan?.name ?? "Particular"}</Item>
        {a.notes && <Item label="Observações" wide>{a.notes}</Item>}
        {a.cancellationReason && <Item label="Motivo do cancelamento" wide>{a.cancellationReason}</Item>}
        <Item label="Lembrete">{a.sendReminder ? "Sim" : "Não"}</Item>
      </dl>

      {(a.rescheduledFromId || a.rescheduledToId) && (
        <div className="flex flex-wrap gap-2 text-xs">
          {a.rescheduledFromId && (
            <button type="button" onClick={() => onOpen(a.rescheduledFromId!)} className="font-semibold text-brand-700 underline">
              ← Ver agendamento original
            </button>
          )}
          {a.rescheduledToId && (
            <button type="button" onClick={() => onOpen(a.rescheduledToId!)} className="font-semibold text-brand-700 underline">
              Ver novo agendamento →
            </button>
          )}
        </div>
      )}
    </div>
  );
}

function Item({ label, wide, children }: { label: string; wide?: boolean; children: React.ReactNode }) {
  return (
    <div className={wide ? "col-span-2" : undefined}>
      <dt className="text-[11px] font-semibold tracking-wide text-slate-400 uppercase">{label}</dt>
      <dd className="text-slate-800">{children}</dd>
    </div>
  );
}

function Actions({
  a,
  clinicId,
  onMode,
  onToast,
}: {
  a: Appointment;
  clinicId: string;
  onMode: (mode: Mode) => void;
  onToast: (message: string) => void;
}) {
  const status = useStatusAction(clinicId);
  const actions = ACTIONS.filter((x) => a.allowedTransitions.includes(x.status));
  const canCancel = a.allowedTransitions.includes("CANCELADO");
  const canReschedule = a.allowedTransitions.includes("REAGENDADO");

  if (actions.length === 0 && !canCancel && !canReschedule) {
    return <p className="rounded-xl bg-slate-50 px-3 py-2 text-xs text-slate-500">Status final: nenhuma ação disponível.</p>;
  }

  return (
    <div className="space-y-3">
      <div className="grid gap-2 sm:grid-cols-2">
        {actions.map(({ action, label, icon: Icon }) => (
          <button
            key={action}
            type="button"
            disabled={status.isPending}
            onClick={() =>
              status.mutate({ id: a.id, action }, { onSuccess: (r) => onToast(`Status alterado para "${STATUS_LABEL[r.status]}".`) })
            }
            className={action === "confirm" || action === "start" || action === "complete" ? primaryButton : secondaryButton}
          >
            <Icon aria-hidden className="size-4" /> {label}
          </button>
        ))}
        {canReschedule && (
          <button type="button" onClick={() => onMode("reschedule")} className={secondaryButton}>
            <Repeat aria-hidden className="size-4" /> Reagendar
          </button>
        )}
        {canCancel && (
          <button
            type="button"
            onClick={() => onMode("cancel")}
            className={cn(secondaryButton, "border-red-200 text-red-700 hover:bg-red-50")}
          >
            <Ban aria-hidden className="size-4" /> Cancelar
          </button>
        )}
      </div>
      {status.error && <ErrorBox error={status.error} />}
    </div>
  );
}

function CancelForm({
  a,
  clinicId,
  onBack,
  onDone,
}: {
  a: Appointment;
  clinicId: string;
  onBack: () => void;
  onDone: (message: string) => void;
}) {
  const { clinic } = useClinic();
  const [reason, setReason] = useState("");
  const cancel = useCancelAppointment(clinicId);
  const hours = clinic?.cancellationMinHours ?? 24;
  // Aviso antecipado; a decisão final de "tardio" é da API, com o relógio do servidor.
  const [late] = useState(() => new Date(a.startsAt).getTime() - Date.now() < hours * 3_600_000);

  return (
    <form
      className="space-y-3 rounded-2xl border border-red-200 bg-red-50/40 p-4"
      onSubmit={(e) => {
        e.preventDefault();
        cancel.mutate(
          { id: a.id, reason },
          { onSuccess: (r) => onDone(r.lateCancellation ? "Cancelado (registrado como tardio)." : "Agendamento cancelado.") },
        );
      }}
    >
      <Field label="Motivo do cancelamento" error={cancel.error instanceof ApiError ? cancel.error.fieldErrors.reason : undefined}>
        <textarea value={reason} onChange={(e) => setReason(e.target.value)} rows={3} maxLength={500} required className={inputClass} />
      </Field>
      {late && (
        <p className="flex items-start gap-2 text-xs text-red-800">
          <TriangleAlert aria-hidden className="mt-0.5 size-3.5 shrink-0" />
          Faltam menos de {hours}h para a consulta: o cancelamento será registrado como tardio (prazo da clínica).
        </p>
      )}
      {cancel.error && <ErrorBox error={cancel.error} />}
      <div className="flex gap-2">
        <button type="button" onClick={onBack} className={secondaryButton}>
          Voltar
        </button>
        <button type="submit" disabled={!reason.trim() || cancel.isPending} className={cn(primaryButton, "bg-red-700 hover:bg-red-800")}>
          {cancel.isPending && <Spinner />} Confirmar cancelamento
        </button>
      </div>
    </form>
  );
}

function RescheduleForm({
  a,
  clinicId,
  onBack,
  onDone,
}: {
  a: Appointment;
  clinicId: string;
  onBack: () => void;
  onDone: (created: Appointment) => void;
}) {
  const [date, setDate] = useState(() => localDateOf(a.startsAt, a.timezone));
  const [startsAt, setStartsAt] = useState<string | null>(null);
  const [reason, setReason] = useState("");
  const reschedule = useRescheduleAppointment(clinicId);

  return (
    <form
      className="space-y-3 rounded-2xl border border-slate-200 p-4"
      onSubmit={(e) => {
        e.preventDefault();
        if (startsAt) reschedule.mutate({ id: a.id, startsAt, reason }, { onSuccess: onDone });
      }}
    >
      <p className="flex items-center gap-2 text-sm font-semibold text-slate-800">
        <CalendarClock aria-hidden className="size-4 text-brand-600" /> Novo horário com {a.professional.name}
      </p>
      <input
        type="date"
        value={date}
        onChange={(e) => {
          if (!e.target.value) return;
          setDate(e.target.value);
          setStartsAt(null);
        }}
        className={inputClass}
      />
      <SlotPicker
        clinicId={clinicId}
        unitId={a.unitId}
        professionalId={a.professional.id}
        serviceId={a.service.id}
        date={date}
        timeZone={a.timezone}
        value={startsAt}
        onChange={setStartsAt}
      />
      <input
        value={reason}
        onChange={(e) => setReason(e.target.value)}
        maxLength={500}
        placeholder="Motivo (opcional)"
        className={inputClass}
      />
      {reschedule.error && <ErrorBox error={reschedule.error} />}
      <div className="flex gap-2">
        <button type="button" onClick={onBack} className={secondaryButton}>
          Voltar
        </button>
        <button type="submit" disabled={!startsAt || reschedule.isPending} className={primaryButton}>
          {reschedule.isPending && <Spinner />} Confirmar reagendamento
        </button>
      </div>
    </form>
  );
}

function Timeline({ clinicId, a }: { clinicId: string; a: Appointment }) {
  const { data } = useAppointmentHistory(clinicId, a.id);
  if (!data?.length) return null;
  return (
    <section>
      <h3 className="mb-3 flex items-center gap-2 text-sm font-semibold text-slate-800">
        <History aria-hidden className="size-4 text-slate-400" /> Histórico de status
      </h3>
      <ol className="space-y-3 border-l-2 border-slate-100 pl-4">
        {data.map((h, i) => (
          <li key={i} className="relative text-sm">
            <span className="absolute top-1.5 -left-[21px] size-2.5 rounded-full bg-brand-500 ring-4 ring-white" />
            <p className="text-slate-800">
              {h.fromStatus ? `${STATUS_LABEL[h.fromStatus]} → ` : ""}
              <span className="font-semibold">{STATUS_LABEL[h.toStatus]}</span>
            </p>
            <p className="text-xs text-slate-500">
              {formatDateTime(h.changedAt, a.timezone)} · {h.changedBy}
            </p>
            {h.reason && <p className="text-xs text-slate-600 italic">“{h.reason}”</p>}
          </li>
        ))}
      </ol>
    </section>
  );
}
