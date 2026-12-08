"use client";

import {
  CalendarDays,
  ClipboardList,
  Cloud,
  HeartPulse,
  Settings,
  Shapes,
  Stethoscope,
  Users,
  type LucideIcon,
} from "lucide-react";
import Link from "next/link";
import { usePathname } from "next/navigation";

import { useClinic } from "@/components/clinic-context";
import { cn } from "@/lib/format";

const NAV: { href: string; label: string; icon: LucideIcon }[] = [
  { href: "/agenda", label: "Agenda & Consultas", icon: CalendarDays },
  { href: "/pacientes", label: "Pacientes", icon: Users },
  { href: "/especialidades", label: "Especialidades & Serviços", icon: Shapes },
  { href: "/profissionais", label: "Médicos & Profissionais", icon: Stethoscope },
  { href: "/prontuario", label: "Prontuário", icon: ClipboardList },
  { href: "/configuracoes", label: "Configurações", icon: Settings },
];

export function Logo() {
  return (
    <Link href="/agenda" className="flex items-center gap-2.5" aria-label="ClinicFlow, ir para a agenda">
      <span className="inline-flex size-9 items-center justify-center rounded-xl bg-brand-800 text-white">
        <HeartPulse aria-hidden className="size-5" />
      </span>
      <span className="text-xl font-bold tracking-tight text-brand-950">
        Clinic<span className="text-brand-500">Flow</span>
      </span>
    </Link>
  );
}

export function Sidebar({ onNavigate }: { onNavigate?: () => void }) {
  const pathname = usePathname();
  const { status } = useClinic();
  const apiStatus =
    status === "success"
      ? { label: "Online", className: "text-brand-600" }
      : status === "pending"
        ? { label: "Acordando…", className: "text-amber-600" }
        : { label: "Offline", className: "text-red-600" };
  return (
    <div className="flex h-full flex-col gap-8 px-5 py-6">
      <Logo />
      <nav aria-label="Menu principal" className="flex-1">
        <ul className="space-y-1">
          {NAV.map(({ href, label, icon: Icon }) => {
            const active = pathname === href || pathname.startsWith(`${href}/`);
            return (
              <li key={href}>
                <Link
                  href={href}
                  onClick={onNavigate}
                  aria-current={active ? "page" : undefined}
                  className={cn(
                    "flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition-colors",
                    active ? "bg-brand-50 text-brand-800" : "text-slate-600 hover:bg-slate-50 hover:text-slate-900",
                  )}
                >
                  <Icon aria-hidden className={cn("size-[18px]", active ? "text-brand-600" : "text-slate-400")} />
                  {label}
                </Link>
              </li>
            );
          })}
        </ul>
      </nav>
      <div className="flex items-center justify-between rounded-xl border border-slate-200 bg-slate-50 px-3 py-2.5 text-xs">
        <span className="flex items-center gap-2 text-slate-600">
          <Cloud aria-hidden className="size-4 text-brand-500" />
          API Spring Boot
        </span>
        <span className={cn("font-semibold", apiStatus.className)}>{apiStatus.label}</span>
      </div>
    </div>
  );
}
