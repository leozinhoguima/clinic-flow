"use client";

import { Bell, MapPin, Menu, Search } from "lucide-react";
import { useRouter } from "next/navigation";
import { useEffect, useRef, useState, type FormEvent } from "react";

import { useClinic } from "@/components/clinic-context";
import { Avatar } from "@/components/ui/avatar";
import { useNotifications } from "@/lib/api/queries";
import type { Notification } from "@/lib/api/types";
import { formatDateTime, formatRelative } from "@/lib/datetime";
import { STATUS_LABEL, cn } from "@/lib/format";

export const DEMO_USER = { name: "Dra. Helena Silveira", role: "Diretoria Clínica" };

export function Topbar({ onOpenMenu }: { onOpenMenu: () => void }) {
  return (
    <header className="sticky top-0 z-30 border-b border-slate-200/80 bg-white/90 backdrop-blur">
      <div className="flex h-16 items-center gap-3 px-4 lg:px-8">
        <button
          type="button"
          onClick={onOpenMenu}
          className="rounded-lg p-2 text-slate-600 hover:bg-slate-100 lg:hidden"
          aria-label="Abrir menu"
        >
          <Menu className="size-5" />
        </button>
        <UnitSelector />
        <PatientSearch />
        <div className="ml-auto flex items-center gap-2">
          <NotificationsMenu />
          <div className="hidden items-center gap-3 border-l border-slate-200 pl-4 sm:flex">
            <Avatar name={DEMO_USER.name} size="sm" />
            <div className="leading-tight">
              <p className="text-sm font-semibold text-slate-900">{DEMO_USER.name}</p>
              <p className="text-xs text-slate-500">{DEMO_USER.role}</p>
            </div>
          </div>
        </div>
      </div>
    </header>
  );
}

/** Seletor de clínica + unidade. Trocar aqui muda o X-Clinic-Id de todas as chamadas. */
function UnitSelector() {
  const { clinics, clinic, unit, select } = useClinic();
  if (!clinic || !unit) return null;
  return (
    <label className="relative flex min-w-0 items-center gap-2 rounded-xl border border-slate-200 bg-white py-2 pr-2 pl-3 text-sm shadow-xs focus-within:border-brand-400">
      <MapPin aria-hidden className="size-4 shrink-0 text-brand-600" />
      <span className="sr-only">Clínica e unidade</span>
      <select
        value={`${clinic.id}|${unit.id}`}
        onChange={(e) => {
          const [clinicId, unitId] = e.target.value.split("|");
          select(clinicId, unitId);
        }}
        className="min-w-0 max-w-[14rem] cursor-pointer truncate bg-transparent font-semibold text-slate-800 outline-none sm:max-w-[22rem]"
      >
        {clinics.map((c) => (
          <optgroup key={c.id} label={c.name}>
            {c.units.map((u) => (
              <option key={u.id} value={`${c.id}|${u.id}`}>
                {c.name} · {u.name} ({u.city}/{u.state})
              </option>
            ))}
          </optgroup>
        ))}
      </select>
    </label>
  );
}

function PatientSearch() {
  const router = useRouter();
  const [term, setTerm] = useState("");
  const onSubmit = (e: FormEvent) => {
    e.preventDefault();
    router.push(`/pacientes?q=${encodeURIComponent(term.trim())}`);
  };
  return (
    <form onSubmit={onSubmit} role="search" className="hidden flex-1 md:block md:max-w-sm">
      <label className="flex items-center gap-2 rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm focus-within:border-brand-400 focus-within:bg-white">
        <Search aria-hidden className="size-4 text-slate-400" />
        <span className="sr-only">Buscar paciente</span>
        <input
          value={term}
          onChange={(e) => setTerm(e.target.value)}
          placeholder="Buscar paciente por nome ou CPF"
          className="w-full bg-transparent outline-none placeholder:text-slate-400"
        />
      </label>
    </form>
  );
}

function NotificationsMenu() {
  const { clinic } = useClinic();
  const { data } = useNotifications(clinic?.id);
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!open) return;
    const close = (e: MouseEvent) => {
      if (!ref.current?.contains(e.target as Node)) setOpen(false);
    };
    document.addEventListener("mousedown", close);
    return () => document.removeEventListener("mousedown", close);
  }, [open]);

  const lateCount = data?.filter((n) => n.lateCancellation).length ?? 0;

  return (
    <div ref={ref} className="relative">
      <button
        type="button"
        onClick={() => setOpen((v) => !v)}
        className="relative rounded-xl p-2 text-slate-600 hover:bg-slate-100"
        aria-label="Notificações"
        aria-expanded={open}
      >
        <Bell className="size-5" />
        {lateCount > 0 && (
          <span className="absolute top-1 right-1 size-2.5 rounded-full bg-red-500 ring-2 ring-white" />
        )}
      </button>
      {open && (
        <div className="absolute right-0 z-40 mt-2 w-[22rem] max-w-[calc(100vw-2rem)] overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xl">
          <div className="border-b border-slate-100 px-4 py-3">
            <p className="text-sm font-semibold">Atividade recente</p>
            <p className="text-xs text-slate-500">Mudanças de status nos agendamentos da clínica</p>
          </div>
          <ul className="max-h-96 divide-y divide-slate-100 overflow-y-auto">
            {(data ?? []).map((n) => (
              <NotificationItem key={n.id} n={n} />
            ))}
            {data?.length === 0 && <li className="px-4 py-6 text-center text-sm text-slate-500">Nada por aqui ainda.</li>}
          </ul>
        </div>
      )}
    </div>
  );
}

function NotificationItem({ n }: { n: Notification }) {
  return (
    <li className="px-4 py-3 text-sm">
      <div className="flex items-start justify-between gap-2">
        <p className="font-medium text-slate-800">{n.patientName}</p>
        <span className="shrink-0 text-xs text-slate-400">{formatRelative(n.changedAt, n.timezone)}</span>
      </div>
      <p className="text-slate-600">
        {n.fromStatus ? `${STATUS_LABEL[n.fromStatus]} → ` : ""}
        <span className={cn("font-medium", n.toStatus === "CANCELADO" ? "text-red-700" : "text-brand-700")}>
          {STATUS_LABEL[n.toStatus]}
        </span>
        {n.lateCancellation && (
          <span className="ml-1.5 rounded-md bg-red-50 px-1.5 py-0.5 text-[11px] font-semibold text-red-700">tardio</span>
        )}
      </p>
      <p className="text-xs text-slate-500">
        {n.professionalName} · {formatDateTime(n.appointmentStartsAt, n.timezone)}
      </p>
    </li>
  );
}
