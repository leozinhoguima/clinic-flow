// Tipos espelhando os DTOs (records) da API Java.
// Instantes são strings ISO-8601 em UTC ("2026-12-08T13:00:00Z").
// Datas locais são "AAAA-MM-DD" e horários locais "HH:mm:ss".

export type UUID = string;
export type IsoInstant = string;
export type LocalDate = string;
export type LocalTime = string;

export interface IdName {
  id: UUID;
  name: string;
}

export interface Unit {
  id: UUID;
  name: string;
  city: string;
  state: string;
  timezone: string;
}

export interface Clinic {
  id: UUID;
  name: string;
  slug: string;
  cancellationMinHours: number;
  units: Unit[];
}

export interface ClinicSettings {
  id: UUID;
  name: string;
  cancellationMinHours: number;
}

export interface Specialty {
  id: UUID;
  name: string;
}

export interface Service {
  id: UUID;
  name: string;
  specialty: IdName;
  durationMinutes: number;
  priceCents: number;
}

export interface InsurancePlan {
  id: UUID;
  name: string;
}

export interface Professional {
  id: UUID;
  name: string;
  registration: string;
  specialty: IdName;
  services: Service[];
}

export type DayOfWeek =
  | "MONDAY"
  | "TUESDAY"
  | "WEDNESDAY"
  | "THURSDAY"
  | "FRIDAY"
  | "SATURDAY"
  | "SUNDAY";

export interface WorkSchedule {
  unitId: UUID;
  roomId: UUID | null;
  dayOfWeek: DayOfWeek;
  start: LocalTime;
  end: LocalTime;
  breakStart: LocalTime | null;
  breakEnd: LocalTime | null;
}

export interface Patient {
  id: UUID;
  name: string;
  cpfMasked: string;
  birthDate: LocalDate;
  phone: string | null;
  email: string | null;
  insurancePlan: IdName | null;
  insuranceMemberNumber: string | null;
}

export interface CreatePatientInput {
  name: string;
  cpf: string;
  birthDate: LocalDate;
  phone?: string;
  email?: string;
  insurancePlanId?: UUID | null;
  insuranceMemberNumber?: string;
}

export type AppointmentStatus =
  | "AGENDADO"
  | "CONFIRMADO"
  | "EM_ATENDIMENTO"
  | "CONCLUIDO"
  | "CANCELADO"
  | "NAO_COMPARECEU"
  | "REAGENDADO";

export type AppointmentType = "PRESENCIAL" | "TELEMEDICINA" | "RETORNO";

export interface Appointment {
  id: UUID;
  unitId: UUID;
  timezone: string;
  professional: { id: UUID; name: string; registration: string };
  patient: { id: UUID; name: string; cpfMasked: string };
  service: { id: UUID; name: string; durationMinutes: number; priceCents: number };
  room: IdName | null;
  insurancePlan: IdName | null;
  type: AppointmentType;
  status: AppointmentStatus;
  startsAt: IsoInstant;
  endsAt: IsoInstant;
  notes: string | null;
  sendReminder: boolean;
  rescheduledFromId: UUID | null;
  rescheduledToId: UUID | null;
  cancellationReason: string | null;
  cancelledAt: IsoInstant | null;
  lateCancellation: boolean;
  allowedTransitions: AppointmentStatus[];
  createdAt: IsoInstant;
}

export interface CreateAppointmentInput {
  unitId: UUID;
  professionalId: UUID;
  patientId: UUID;
  serviceId: UUID;
  type: AppointmentType;
  startsAt: IsoInstant;
  insurancePlanId: UUID | null;
  notes: string;
  sendReminder: boolean;
}

export interface StatusHistory {
  fromStatus: AppointmentStatus | null;
  toStatus: AppointmentStatus;
  changedBy: string;
  changedAt: IsoInstant;
  reason: string | null;
}

export interface Notification {
  id: UUID;
  appointmentId: UUID;
  patientName: string;
  professionalName: string;
  fromStatus: AppointmentStatus | null;
  toStatus: AppointmentStatus;
  changedBy: string;
  changedAt: IsoInstant;
  reason: string | null;
  appointmentStartsAt: IsoInstant;
  timezone: string;
  lateCancellation: boolean;
}

export interface Availability {
  professionalId: UUID;
  unitId: UUID;
  serviceId: UUID;
  date: LocalDate;
  timezone: string;
  durationMinutes: number;
  slots: { startsAt: IsoInstant; endsAt: IsoInstant }[];
}

export type SlotKind = "FREE" | "PAST" | "BREAK" | "BLOCKED" | "APPOINTMENT";

export interface AgendaSlot {
  kind: SlotKind;
  startsAt: IsoInstant;
  endsAt: IsoInstant;
  label: string | null;
  appointment: Appointment | null;
}

export interface AgendaProfessional {
  id: UUID;
  name: string;
  registration: string;
  specialty: IdName;
  room: IdName | null;
  shifts: { start: LocalTime; end: LocalTime; breakStart: LocalTime | null; breakEnd: LocalTime | null }[];
  services: Service[];
  onDuty: boolean;
  freeSlots: number;
  slots: AgendaSlot[];
}

export interface AgendaDay {
  unit: Unit;
  date: LocalDate;
  dayStart: IsoInstant;
  dayEnd: IsoInstant;
  now: IsoInstant;
  summary: { professionals: number; professionalsOnDuty: number; freeSlots: number; appointments: number };
  professionals: AgendaProfessional[];
}

/** Corpo de erro padrão da API (RFC 9457 Problem Details). */
export interface ProblemDetail {
  type?: string;
  title?: string;
  status: number;
  detail?: string;
  errors?: Record<string, string>;
}
