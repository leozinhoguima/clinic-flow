"use client";

import { BellRing, CalendarPlus, Clock, UserRound } from "lucide-react";
import Link from "next/link";
import { useState, type FormEvent } from "react";

import { PatientPicker } from "@/components/patients/patient-picker";
import { ErrorBox } from "@/components/ui/error-box";
import { Field, SidePanel, inputClass, primaryButton, secondaryButton } from "@/components/ui/side-panel";
import { Spinner } from "@/components/ui/spinner";
import { ApiError } from "@/lib/api/client";
import { useAvailability, useCreateAppointment, useInsurancePlans } from "@/lib/api/queries";
import type { AgendaProfessional, Appointment, AppointmentType, Patient, Unit } from "@/lib/api/types";
import { browserTimeZone, formatDateTime, formatLongDate, formatTime, inOtherZone, zoneCity } from "@/lib/datetime";
import { TYPE_LABEL, cn, formatPrice, typeOfService } from "@/lib/format";

import { SlotPicker } from "./slot-picker";

export interface NewAppointmentPrefill {
  professionalId?: string;
  startsAt?: string;
  /** Espaço livre a partir de startsAt: escolhemos o primeiro serviço que cabe nele. */
  freeMinutes?: number;
}

interface Props {
  clinicId: string;
  unit: Unit;
  date: string;
  professionals: AgendaProfessional[];
  prefill: NewAppointmentPrefill;
  onClose: () => void;
  onCreated: (appointment: Appointment) => void;
}

/**
 * Painel "Novo Agendamento". O estado inicial vem do bloco clicado na grade
 * (profissional + horário); o componente é recriado (key) a cada abertura.
 * Os horários oferecidos vêm da API (/availability), que aplica jornada,
 * intervalo, bloqueios e conflitos; a criação ainda pode ser recusada (409)
 * se alguém ocupar o horário no meio do caminho.
 */
export function NewAppointmentPanel({ clinicId, unit, date: initialDate, professionals, prefill, onClose, onCreated }: Props) {
  const [professionalId, setProfessionalId] = useState(prefill.professionalId ?? professionals[0]?.id ?? "");
  const professional = professionals.find((p) => p.id === professionalId);
  const [serviceId, setServiceId] = useState(() => {
    const services = professional?.services ?? [];
    const fits = prefill.freeMinutes ? services.find((s) => s.durationMinutes <= prefill.freeMinutes!) : undefined;
    return (fits ?? services[0])?.id ?? "";
  });
  const service = professional?.services.find((s) => s.id === serviceId);
  const [type, setType] = useState<AppointmentType>(typeOfService(service?.name));
  const [date, setDate] = useState(initialDate);
  const [startsAt, setStartsAt] = useState<string | null>(prefill.startsAt ?? null);
  const [patient, setPatient] = useState<Patient | null>(null);
  const [insuranceChoice, setInsuranceChoice] = useState<string | undefined>(undefined);
  const [notes, setNotes] = useState("");
  const [sendReminder, setSendReminder] = useState(true);

  const plans = useInsurancePlans(clinicId);
  const create = useCreateAppointment(clinicId);
  // Mesma consulta do SlotPicker (o React Query reaproveita o cache): o horário
  // vindo da grade pode não caber no serviço escolhido (ex.: 30 min livres e um
  // serviço de 40 min), e aí avisamos antes de enviar.
  const availability = useAvailability(clinicId, { professionalId, unitId: unit.id, serviceId, date });
  const slotFits = !startsAt || !availability.data || availability.data.slots.some((s) => s.startsAt === startsAt);

  // Convênio: por padrão, o do paciente; o usuário pode trocar.
  const insurancePlanId = insuranceChoice ?? patient?.insurancePlan?.id ?? "";
  const fieldErrors = create.error instanceof ApiError ? create.error.fieldErrors : {};
  const canSubmit = Boolean(professional && service && startsAt && patient && slotFits) && !create.isPending;
  const browserZone = browserTimeZone();
  const elsewhere = startsAt ? inOtherZone(startsAt, unit.timezone, browserZone) : null;

  const changeProfessional = (id: string) => {
    const p = professionals.find((x) => x.id === id);
    setProfessionalId(id);
    setServiceId(p?.services[0]?.id ?? "");
    setType(typeOfService(p?.services[0]?.name));
    setStartsAt(null);
  };

  const changeService = (id: string) => {
    setServiceId(id);
    setType(typeOfService(professional?.services.find((s) => s.id === id)?.name));
    setStartsAt(null);
  };

  const submit = (e: FormEvent) => {
    e.preventDefault();
    if (!canSubmit || !patient || !startsAt) return;
    create.mutate(
      {
        unitId: unit.id,
        professionalId,
        patientId: patient.id,
        serviceId,
        type,
        startsAt,
        insurancePlanId: insurancePlanId || null,
        notes,
        sendReminder,
      },
      { onSuccess: onCreated },
    );
  };

  return (
    <SidePanel
      title="Novo Agendamento"
      subtitle={`${unit.name} · horários de ${zoneCity(unit.timezone)}`}
      icon={CalendarPlus}
      onClose={onClose}
      footer={
        <div className="flex gap-3">
          <button type="button" onClick={onClose} className={secondaryButton}>
            Cancelar
          </button>
          <button type="submit" form="new-appointment" disabled={!canSubmit} className={cn(primaryButton, "flex-1")}>
            {create.isPending && <Spinner />} Confirmar agendamento
          </button>
        </div>
      }
    >
      <form id="new-appointment" onSubmit={submit} className="space-y-5">
        {professional && (
          <div className="rounded-2xl bg-brand-50/70 p-4">
            <p className="text-[11px] font-semibold tracking-wide text-brand-700 uppercase">Especialista</p>
            <p className="font-semibold text-slate-900">{professional.name}</p>
            <p className="text-xs text-slate-600">
              {professional.specialty.name} · {professional.registration}
              {professional.room && type !== "TELEMEDICINA" ? ` · ${professional.room.name}` : ""}
            </p>
            {startsAt && service && (
              <p className="mt-2 flex items-center gap-1.5 text-sm font-medium text-brand-800">
                <Clock aria-hidden className="size-4" />
                {formatDateTime(startsAt, unit.timezone)} ({service.durationMinutes} min)
              </p>
            )}
            {elsewhere && (
              <p className="mt-1 text-xs text-slate-500">
                No seu fuso ({zoneCity(browserZone)}): {elsewhere.time}
                {elsewhere.dayShift !== 0 && ` (${elsewhere.dayShift > 0 ? "+" : ""}${elsewhere.dayShift} dia)`}
              </p>
            )}
          </div>
        )}

        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Profissional">
            <select value={professionalId} onChange={(e) => changeProfessional(e.target.value)} className={inputClass}>
              {professionals.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.name}
                </option>
              ))}
            </select>
          </Field>
          <Field label="Serviço" error={fieldErrors.serviceId}>
            <select value={serviceId} onChange={(e) => changeService(e.target.value)} className={inputClass}>
              {professional?.services.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.name} · {formatPrice(s.priceCents)}
                </option>
              ))}
            </select>
          </Field>
        </div>

        <Field label="Tipo de atendimento" error={fieldErrors.type}>
          <div className="grid grid-cols-3 gap-2">
            {(Object.keys(TYPE_LABEL) as AppointmentType[]).map((t) => (
              <button
                key={t}
                type="button"
                onClick={() => setType(t)}
                aria-pressed={type === t}
                className={cn(
                  "rounded-xl border px-2 py-2 text-sm font-medium",
                  type === t ? "border-brand-700 bg-brand-700 text-white" : "border-slate-200 text-slate-700 hover:bg-slate-50",
                )}
              >
                {TYPE_LABEL[t]}
              </button>
            ))}
          </div>
        </Field>

        <Field label="Data e horário" hint={<span className="text-xs text-slate-500">{formatLongDate(date)}</span>} error={fieldErrors.startsAt}>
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
          <div className="pt-2">
            <SlotPicker
              clinicId={clinicId}
              unitId={unit.id}
              professionalId={professionalId}
              serviceId={serviceId}
              date={date}
              timeZone={unit.timezone}
              value={startsAt}
              onChange={setStartsAt}
            />
          </div>
          {!slotFits && startsAt && (
            <p className="rounded-xl bg-amber-50 px-3 py-2 text-xs text-amber-800">
              O horário {formatTime(startsAt, unit.timezone)} não comporta {service?.name ?? "este serviço"} (
              {service?.durationMinutes} min). Escolha um dos horários acima ou outro serviço.
            </p>
          )}
        </Field>

        <Field
          label="Paciente"
          error={fieldErrors.patientId}
          hint={
            <Link href="/pacientes?novo=1" className="text-xs font-semibold text-brand-700 hover:underline">
              + Cadastrar novo
            </Link>
          }
        >
          <PatientPicker clinicId={clinicId} value={patient} onChange={setPatient} />
        </Field>

        <Field label="Convênio / operadora">
          <select value={insurancePlanId} onChange={(e) => setInsuranceChoice(e.target.value)} className={inputClass}>
            <option value="">Particular</option>
            {plans.data?.map((p) => (
              <option key={p.id} value={p.id}>
                {p.name}
              </option>
            ))}
          </select>
          {patient?.insurancePlan && insurancePlanId === patient.insurancePlan.id && patient.insuranceMemberNumber && (
            <p className="flex items-center gap-1.5 text-xs text-slate-500">
              <UserRound aria-hidden className="size-3.5" /> Carteirinha {patient.insuranceMemberNumber}
            </p>
          )}
        </Field>

        <Field label="Observações e queixa principal" error={fieldErrors.notes}>
          <textarea
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            rows={3}
            maxLength={1000}
            placeholder="Ex.: check-up anual, renovação de receita…"
            className={inputClass}
          />
        </Field>

        <label className="flex cursor-pointer items-start gap-3 rounded-2xl border border-slate-200 p-4">
          <input
            type="checkbox"
            checked={sendReminder}
            onChange={(e) => setSendReminder(e.target.checked)}
            className="mt-0.5 size-4 accent-brand-700"
          />
          <span className="text-sm">
            <span className="flex items-center gap-1.5 font-semibold text-slate-800">
              <BellRing aria-hidden className="size-4 text-brand-600" /> Enviar lembrete ao paciente
            </span>
            <span className="text-xs text-slate-500">
              Lembrete 24h antes com pedido de confirmação. Na demonstração, só registramos a preferência.
            </span>
          </span>
        </label>

        {create.error && <ErrorBox error={create.error} />}
      </form>
    </SidePanel>
  );
}
