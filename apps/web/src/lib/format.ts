import type { AppointmentStatus, AppointmentType } from "./api/types";

const money = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });

/** Centavos -> "R$ 380,00". Zero aparece como "Cortesia" (ex.: retorno). */
export function formatPrice(cents: number): string {
  return cents === 0 ? "Cortesia" : money.format(cents / 100);
}

/** "Dr. Ricardo Menezes" -> "RM" (ignora o título). */
export function initials(name: string): string {
  const parts = name.replace(/^(Dra?\.)\s+/i, "").split(/\s+/).filter(Boolean);
  return ((parts[0]?.[0] ?? "") + (parts.length > 1 ? parts[parts.length - 1][0] : "")).toUpperCase();
}

export const STATUS_LABEL: Record<AppointmentStatus, string> = {
  AGENDADO: "Aguardando confirmação",
  CONFIRMADO: "Confirmado",
  EM_ATENDIMENTO: "Em atendimento",
  CONCLUIDO: "Concluído",
  CANCELADO: "Cancelado",
  NAO_COMPARECEU: "Não compareceu",
  REAGENDADO: "Reagendado",
};

export const TYPE_LABEL: Record<AppointmentType, string> = {
  PRESENCIAL: "Presencial",
  TELEMEDICINA: "Telemedicina",
  RETORNO: "Retorno",
};

/** Grupo visual da legenda (disponível, confirmado, aguardando, ocupado). */
export type SlotTone = "available" | "confirmed" | "waiting" | "busy" | "past";

export function toneOfStatus(status: AppointmentStatus): SlotTone {
  switch (status) {
    case "AGENDADO":
      return "waiting";
    case "CONFIRMADO":
    case "EM_ATENDIMENTO":
      return "confirmed";
    default:
      return "busy";
  }
}

/** Classes Tailwind de cada tom (badge e bloco da grade). */
export const TONE_STYLES: Record<SlotTone, { block: string; dot: string; badge: string }> = {
  available: {
    block: "border-brand-200 bg-white text-brand-900 hover:border-brand-500 hover:bg-brand-50",
    dot: "bg-brand-500",
    badge: "bg-brand-50 text-brand-700 ring-brand-200",
  },
  confirmed: {
    block: "border-brand-800 bg-brand-800 text-white hover:bg-brand-900",
    dot: "bg-brand-800",
    badge: "bg-brand-800 text-white ring-brand-800",
  },
  waiting: {
    block: "border-amber-300 bg-amber-50 text-amber-900 hover:border-amber-400",
    dot: "bg-amber-400",
    badge: "bg-amber-50 text-amber-800 ring-amber-200",
  },
  busy: {
    block: "border-slate-200 bg-slate-100 text-slate-500 hover:border-slate-300",
    dot: "bg-slate-300",
    badge: "bg-slate-100 text-slate-600 ring-slate-200",
  },
  past: {
    block: "border-dashed border-slate-200 bg-white text-slate-300",
    dot: "bg-slate-200",
    badge: "bg-slate-50 text-slate-400 ring-slate-200",
  },
};

export function cn(...classes: (string | false | null | undefined)[]): string {
  return classes.filter(Boolean).join(" ");
}

/**
 * Tipo sugerido para um serviço. O catálogo não tem campo de tipo: a convenção
 * do seed é o nome começar com "Tele" (telemedicina) ou "Retorno".
 */
export function typeOfService(serviceName: string | undefined): AppointmentType {
  if (serviceName?.startsWith("Tele")) return "TELEMEDICINA";
  if (serviceName?.startsWith("Retorno")) return "RETORNO";
  return "PRESENCIAL";
}
