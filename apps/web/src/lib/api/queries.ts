"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import { api, qs } from "./client";
import type {
  AgendaDay,
  Appointment,
  Availability,
  Clinic,
  ClinicSettings,
  CreateAppointmentInput,
  CreatePatientInput,
  InsurancePlan,
  LocalDate,
  Notification,
  Patient,
  Professional,
  Service,
  Specialty,
  StatusHistory,
  UUID,
  WorkSchedule,
} from "./types";

// ---------------------------------------------------------------- consultas

export function useClinics() {
  return useQuery({ queryKey: ["clinics"], queryFn: ({ signal }) => api.get<Clinic[]>("/api/clinics", { signal }) });
}

export function useAgenda(clinicId: UUID | undefined, unitId: UUID | undefined, date: LocalDate | undefined, specialtyId?: UUID) {
  return useQuery({
    queryKey: ["agenda", clinicId, unitId, date, specialtyId ?? null],
    queryFn: ({ signal }) =>
      api.get<AgendaDay>(`/api/agenda${qs({ unitId, date, specialtyId })}`, { clinicId, signal }),
    enabled: Boolean(clinicId && unitId && date),
    placeholderData: keepPreviousData,
    refetchInterval: 60_000,
  });
}

export function useAvailability(
  clinicId: UUID | undefined,
  params: { professionalId?: UUID; unitId?: UUID; serviceId?: UUID; date?: LocalDate },
) {
  const { professionalId, unitId, serviceId, date } = params;
  return useQuery({
    queryKey: ["availability", clinicId, professionalId, unitId, serviceId, date],
    queryFn: ({ signal }) =>
      api.get<Availability>(`/api/professionals/${professionalId}/availability${qs({ unitId, serviceId, date })}`, {
        clinicId,
        signal,
      }),
    enabled: Boolean(clinicId && professionalId && unitId && serviceId && date),
  });
}

export function usePatients(clinicId: UUID | undefined, q: string) {
  return useQuery({
    queryKey: ["patients", clinicId, q],
    queryFn: ({ signal }) => api.get<Patient[]>(`/api/patients${qs({ q })}`, { clinicId, signal }),
    enabled: Boolean(clinicId),
    placeholderData: keepPreviousData,
  });
}

export function useProfessionals(clinicId: UUID | undefined) {
  return useQuery({
    queryKey: ["professionals", clinicId],
    queryFn: ({ signal }) => api.get<Professional[]>("/api/professionals", { clinicId, signal }),
    enabled: Boolean(clinicId),
  });
}

export function useProfessionalSchedule(clinicId: UUID | undefined, professionalId: UUID) {
  return useQuery({
    queryKey: ["schedule", clinicId, professionalId],
    queryFn: ({ signal }) => api.get<WorkSchedule[]>(`/api/professionals/${professionalId}/schedule`, { clinicId, signal }),
    enabled: Boolean(clinicId),
  });
}

export function useSpecialties(clinicId: UUID | undefined) {
  return useQuery({
    queryKey: ["specialties", clinicId],
    queryFn: ({ signal }) => api.get<Specialty[]>("/api/specialties", { clinicId, signal }),
    enabled: Boolean(clinicId),
  });
}

export function useServices(clinicId: UUID | undefined) {
  return useQuery({
    queryKey: ["services", clinicId],
    queryFn: ({ signal }) => api.get<Service[]>("/api/services", { clinicId, signal }),
    enabled: Boolean(clinicId),
  });
}

export function useInsurancePlans(clinicId: UUID | undefined) {
  return useQuery({
    queryKey: ["insurance-plans", clinicId],
    queryFn: ({ signal }) => api.get<InsurancePlan[]>("/api/insurance-plans", { clinicId, signal }),
    enabled: Boolean(clinicId),
  });
}

export function useSettings(clinicId: UUID | undefined) {
  return useQuery({
    queryKey: ["settings", clinicId],
    queryFn: ({ signal }) => api.get<ClinicSettings>("/api/settings", { clinicId, signal }),
    enabled: Boolean(clinicId),
  });
}

export function useNotifications(clinicId: UUID | undefined) {
  return useQuery({
    queryKey: ["notifications", clinicId],
    queryFn: ({ signal }) => api.get<Notification[]>("/api/notifications?limit=15", { clinicId, signal }),
    enabled: Boolean(clinicId),
    refetchInterval: 60_000,
  });
}

export function useAppointment(clinicId: UUID | undefined, id: UUID | null) {
  return useQuery({
    queryKey: ["appointment", clinicId, id],
    queryFn: ({ signal }) => api.get<Appointment>(`/api/appointments/${id}`, { clinicId, signal }),
    enabled: Boolean(clinicId && id),
  });
}

export function useAppointmentHistory(clinicId: UUID | undefined, id: UUID | null) {
  return useQuery({
    queryKey: ["history", clinicId, id],
    queryFn: ({ signal }) => api.get<StatusHistory[]>(`/api/appointments/${id}/history`, { clinicId, signal }),
    enabled: Boolean(clinicId && id),
  });
}

// ---------------------------------------------------------------- alterações

/** Depois de qualquer mudança em agendamentos, recarrega agenda, notificações e detalhes. */
function useInvalidateScheduling() {
  const client = useQueryClient();
  return () =>
    Promise.all(
      ["agenda", "availability", "notifications", "appointment", "history"].map((key) =>
        client.invalidateQueries({ queryKey: [key] }),
      ),
    );
}

export function useCreateAppointment(clinicId: UUID | undefined) {
  const invalidate = useInvalidateScheduling();
  return useMutation({
    mutationFn: (input: CreateAppointmentInput) => api.post<Appointment>("/api/appointments", { clinicId, body: input }),
    onSuccess: invalidate,
  });
}

export type StatusAction = "confirm" | "start" | "complete" | "no-show";

export function useStatusAction(clinicId: UUID | undefined) {
  const invalidate = useInvalidateScheduling();
  return useMutation({
    mutationFn: ({ id, action }: { id: UUID; action: StatusAction }) =>
      api.post<Appointment>(`/api/appointments/${id}/${action}`, { clinicId }),
    onSuccess: invalidate,
  });
}

export function useCancelAppointment(clinicId: UUID | undefined) {
  const invalidate = useInvalidateScheduling();
  return useMutation({
    mutationFn: ({ id, reason }: { id: UUID; reason: string }) =>
      api.post<Appointment>(`/api/appointments/${id}/cancel`, { clinicId, body: { reason } }),
    onSuccess: invalidate,
  });
}

export function useRescheduleAppointment(clinicId: UUID | undefined) {
  const invalidate = useInvalidateScheduling();
  return useMutation({
    mutationFn: ({ id, startsAt, reason }: { id: UUID; startsAt: string; reason: string }) =>
      api.post<Appointment>(`/api/appointments/${id}/reschedule`, { clinicId, body: { startsAt, reason } }),
    onSuccess: invalidate,
  });
}

export function useCreatePatient(clinicId: UUID | undefined) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (input: CreatePatientInput) => api.post<Patient>("/api/patients", { clinicId, body: input }),
    onSuccess: () => client.invalidateQueries({ queryKey: ["patients"] }),
  });
}

export function useUpdateSettings(clinicId: UUID | undefined) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (cancellationMinHours: number) =>
      api.put<ClinicSettings>("/api/settings", { clinicId, body: { cancellationMinHours } }),
    onSuccess: () =>
      Promise.all([
        client.invalidateQueries({ queryKey: ["settings"] }),
        client.invalidateQueries({ queryKey: ["clinics"] }),
      ]),
  });
}
