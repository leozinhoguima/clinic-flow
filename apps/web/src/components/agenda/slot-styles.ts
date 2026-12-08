import type { AgendaSlot } from "@/lib/api/types";
import { TONE_STYLES, toneOfStatus, type SlotTone } from "@/lib/format";

/** Tom visual de um bloco da grade, seguindo a legenda da tela. */
export function toneOfSlot(slot: AgendaSlot): SlotTone {
  switch (slot.kind) {
    case "FREE":
      return "available";
    case "PAST":
      return "past";
    case "APPOINTMENT":
      return slot.appointment ? toneOfStatus(slot.appointment.status) : "busy";
    default:
      return "busy";
  }
}

export const LEGEND: { tone: SlotTone; label: string }[] = [
  { tone: "available", label: "Disponível" },
  { tone: "confirmed", label: "Confirmado" },
  { tone: "waiting", label: "Aguardando" },
  { tone: "busy", label: "Ocupado/Pausa" },
];

export { TONE_STYLES };
