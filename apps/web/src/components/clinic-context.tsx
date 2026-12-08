"use client";

import { createContext, useCallback, useContext, useMemo, useSyncExternalStore, type ReactNode } from "react";

import { useClinics } from "@/lib/api/queries";
import type { Clinic, Unit } from "@/lib/api/types";

/**
 * Clínica e unidade escolhidas no seletor do topo, guardadas no localStorage.
 * Como o projeto não tem login, é isso que define o cabeçalho X-Clinic-Id
 * enviado em todas as chamadas.
 */
interface ClinicContextValue {
  clinics: Clinic[];
  clinic: Clinic | undefined;
  unit: Unit | undefined;
  select: (clinicId: string, unitId: string) => void;
  status: "pending" | "error" | "success";
  error: Error | null;
  retry: () => void;
}

const ClinicContext = createContext<ClinicContextValue | null>(null);
const STORAGE_KEY = "clinicflow.selection";
const CHANGE_EVENT = "clinicflow:selection";

// useSyncExternalStore lê o localStorage sem causar diferença entre servidor e navegador.
function subscribe(callback: () => void) {
  window.addEventListener("storage", callback);
  window.addEventListener(CHANGE_EVENT, callback);
  return () => {
    window.removeEventListener("storage", callback);
    window.removeEventListener(CHANGE_EVENT, callback);
  };
}
const getSnapshot = () => window.localStorage.getItem(STORAGE_KEY);
const getServerSnapshot = () => null;

export function ClinicProvider({ children }: { children: ReactNode }) {
  const query = useClinics();
  const stored = useSyncExternalStore(subscribe, getSnapshot, getServerSnapshot);

  const select = useCallback((clinicId: string, unitId: string) => {
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify({ clinicId, unitId }));
    window.dispatchEvent(new Event(CHANGE_EVENT));
  }, []);

  const { data, status, error, refetch } = query;
  const value = useMemo<ClinicContextValue>(() => {
    const clinics = data ?? [];
    const saved = parse(stored);
    const clinic = clinics.find((c) => c.id === saved?.clinicId) ?? clinics[0];
    const unit = clinic?.units.find((u) => u.id === saved?.unitId) ?? clinic?.units[0];
    return {
      clinics,
      clinic,
      unit,
      select,
      status,
      error,
      retry: () => void refetch(),
    };
  }, [data, status, error, refetch, stored, select]);

  return <ClinicContext.Provider value={value}>{children}</ClinicContext.Provider>;
}

function parse(raw: string | null): { clinicId: string; unitId: string } | null {
  if (!raw) return null;
  try {
    return JSON.parse(raw) as { clinicId: string; unitId: string };
  } catch {
    return null;
  }
}

export function useClinic(): ClinicContextValue {
  const ctx = useContext(ClinicContext);
  if (!ctx) throw new Error("useClinic precisa estar dentro de <ClinicProvider>");
  return ctx;
}
