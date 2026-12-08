/**
 * Único módulo do web que lida com fuso horário.
 *
 * Regra: a API manda instantes em UTC + o fuso da unidade. A tela SEMPRE mostra
 * o horário local da UNIDADE (não o do navegador). Uma consulta às 23:30 em
 * Manaus aparece como 23:30 para quem está em São Paulo (onde já é 00:30 do dia
 * seguinte), com um aviso quando o fuso do navegador é diferente.
 */
import { TZDate, tz } from "@date-fns/tz";
import { addDays as addDaysFns, differenceInCalendarDays, format } from "date-fns";
import { ptBR } from "date-fns/locale";

import type { IsoInstant, LocalDate } from "./api/types";

const UTC = "UTC";

/** Fuso do navegador (ex.: "America/Sao_Paulo"). */
export function browserTimeZone(): string {
  return Intl.DateTimeFormat().resolvedOptions().timeZone;
}

/** "Hoje" no fuso da unidade, como AAAA-MM-DD. */
export function todayIn(timeZone: string, now: Date = new Date()): LocalDate {
  return format(now, "yyyy-MM-dd", { in: tz(timeZone) });
}

/** Data local (AAAA-MM-DD) de um instante, no fuso informado. */
export function localDateOf(instant: IsoInstant, timeZone: string): LocalDate {
  return format(new Date(instant), "yyyy-MM-dd", { in: tz(timeZone) });
}

/** "14:30" no fuso da unidade. */
export function formatTime(instant: IsoInstant, timeZone: string): string {
  return format(new Date(instant), "HH:mm", { in: tz(timeZone) });
}

/** "ter, 08/12 às 14:30" no fuso informado. */
export function formatDateTime(instant: IsoInstant, timeZone: string): string {
  return format(new Date(instant), "EEE, dd/MM 'às' HH:mm", { in: tz(timeZone), locale: ptBR });
}

/** Instante relativo curto: "há 5 min", "há 3 h", "ontem 14:20". */
export function formatRelative(instant: IsoInstant, timeZone: string, now: Date = new Date()): string {
  const diffMin = Math.round((now.getTime() - new Date(instant).getTime()) / 60000);
  if (diffMin < 1) return "agora";
  if (diffMin < 60) return `há ${diffMin} min`;
  if (diffMin < 24 * 60) return `há ${Math.round(diffMin / 60)} h`;
  return formatDateTime(instant, timeZone);
}

/** Interpreta "AAAA-MM-DD" como dia de calendário (sem fuso), ao meio-dia UTC para evitar bordas. */
function calendarDay(date: LocalDate): TZDate {
  const [y, m, d] = date.split("-").map(Number);
  return new TZDate(y, m - 1, d, 12, 0, UTC);
}

export function addDays(date: LocalDate, days: number): LocalDate {
  return format(addDaysFns(calendarDay(date), days), "yyyy-MM-dd", { in: tz(UTC) });
}

/** "terça-feira, 8 de dezembro" */
export function formatLongDate(date: LocalDate): string {
  return format(calendarDay(date), "EEEE, d 'de' MMMM", { in: tz(UTC), locale: ptBR });
}

/** "08 dez" */
export function formatShortDate(date: LocalDate): string {
  return format(calendarDay(date), "dd MMM", { in: tz(UTC), locale: ptBR });
}

/** "08/12/1990" */
export function formatBirthDate(date: LocalDate): string {
  return format(calendarDay(date), "dd/MM/yyyy", { in: tz(UTC) });
}

export function ageFrom(birthDate: LocalDate, today: LocalDate): number {
  const [by, bm, bd] = birthDate.split("-").map(Number);
  const [ty, tm, td] = today.split("-").map(Number);
  return ty - by - (tm < bm || (tm === bm && td < bd) ? 1 : 0);
}

/** Diferença em dias de calendário entre duas datas locais (b - a). */
export function daysBetween(a: LocalDate, b: LocalDate): number {
  return differenceInCalendarDays(calendarDay(b), calendarDay(a));
}

/** "HH:mm:ss" -> "HH:mm" */
export function shortTime(time: string): string {
  return time.slice(0, 5);
}

/** Abreviação legível do fuso: "UTC−4". */
export function utcOffsetLabel(timeZone: string, at: Date = new Date()): string {
  const offset = format(at, "xxx", { in: tz(timeZone) }); // "-04:00"
  const sign = offset.startsWith("-") ? "−" : "+";
  const [h, m] = offset.slice(1).split(":").map(Number);
  return `UTC${sign}${h}${m ? `:${String(m).padStart(2, "0")}` : ""}`;
}

/** Nome curto do fuso: "America/Manaus" -> "Manaus". */
export function zoneCity(timeZone: string): string {
  return timeZone.split("/").pop()?.replace(/_/g, " ") ?? timeZone;
}

/**
 * Como o mesmo instante aparece em outro fuso, quando difere da unidade.
 * Ex.: 23:30 em Manaus -> { time: "00:30", dayShift: 1 } em São Paulo.
 */
export function inOtherZone(
  instant: IsoInstant,
  unitZone: string,
  otherZone: string,
): { time: string; dayShift: number } | null {
  if (unitZone === otherZone) return null;
  const unitTime = formatTime(instant, unitZone);
  const otherTime = formatTime(instant, otherZone);
  const dayShift = daysBetween(localDateOf(instant, unitZone), localDateOf(instant, otherZone));
  if (unitTime === otherTime && dayShift === 0) return null;
  return { time: otherTime, dayShift };
}
