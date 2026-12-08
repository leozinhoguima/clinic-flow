"use client";

import { X } from "lucide-react";
import { useState, type ReactNode } from "react";

import { cn } from "@/lib/format";

import { ServerWakeGate } from "./server-wake-gate";
import { Sidebar } from "./sidebar";
import { Topbar } from "./topbar";

export function AppShell({ children }: { children: ReactNode }) {
  const [menuOpen, setMenuOpen] = useState(false);
  return (
    <div className="min-h-screen">
      {/* Menu lateral fixo no desktop */}
      <aside className="fixed inset-y-0 left-0 z-40 hidden w-72 border-r border-slate-200 bg-white lg:block">
        <Sidebar />
      </aside>

      {/* Menu em gaveta no celular */}
      <div className={cn("fixed inset-0 z-50 lg:hidden", menuOpen ? "" : "pointer-events-none")}>
        <div
          className={cn("absolute inset-0 bg-slate-900/30 transition-opacity", menuOpen ? "opacity-100" : "opacity-0")}
          onClick={() => setMenuOpen(false)}
        />
        <aside
          className={cn(
            "absolute inset-y-0 left-0 w-72 bg-white shadow-xl transition-transform",
            menuOpen ? "translate-x-0" : "-translate-x-full",
          )}
        >
          <button
            type="button"
            onClick={() => setMenuOpen(false)}
            className="absolute top-5 right-4 rounded-lg p-1.5 text-slate-500 hover:bg-slate-100"
            aria-label="Fechar menu"
          >
            <X className="size-5" />
          </button>
          <Sidebar onNavigate={() => setMenuOpen(false)} />
        </aside>
      </div>

      <div className="lg:pl-72">
        <div className="bg-brand-900 px-4 py-1.5 text-center text-xs font-medium text-brand-50">
          Ambiente de demonstração · dados fictícios
        </div>
        <Topbar onOpenMenu={() => setMenuOpen(true)} />
        <main className="px-4 py-6 lg:px-8">
          <ServerWakeGate>{children}</ServerWakeGate>
        </main>
      </div>
    </div>
  );
}
