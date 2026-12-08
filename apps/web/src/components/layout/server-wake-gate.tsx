"use client";

import { Coffee } from "lucide-react";
import { useEffect, useState, type ReactNode } from "react";

import { useClinic } from "@/components/clinic-context";
import { ErrorBox } from "@/components/ui/error-box";
import { Spinner } from "@/components/ui/spinner";

/**
 * A API roda num plano gratuito que "dorme" sem uso e leva de 1 a 2 minutos
 * para acordar. Enquanto a primeira resposta não chega, mostramos uma tela amigável
 * em vez de um erro (o React Query continua tentando em segundo plano).
 *
 * Os {children} são SEMPRE renderizados (o Next valida a navegação instantânea
 * de cada página no prerender); cada página não mostra nada sem clínica escolhida.
 */
export function ServerWakeGate({ children }: { children: ReactNode }) {
  return (
    <>
      <WakeStatus />
      {children}
    </>
  );
}

function WakeStatus() {
  const { status, error, retry, clinics } = useClinic();
  const seconds = useElapsedSeconds(status === "pending");

  if (status === "pending") {
    if (seconds < 2) return <CenteredSpinner />;
    return (
      <div className="mx-auto flex max-w-md flex-col items-center gap-4 px-6 py-24 text-center">
        <span className="inline-flex size-14 items-center justify-center rounded-2xl bg-brand-50 text-brand-600">
          <Coffee className="size-7" aria-hidden />
        </span>
        <h1 className="text-xl font-semibold text-slate-900">Acordando o servidor…</h1>
        <p className="text-sm text-slate-600">
          A API desta demonstração fica num plano gratuito que hiberna quando ninguém usa. A primeira visita pode levar
          de 1 a 2 minutos; depois disso tudo fica rápido.
        </p>
        <div className="h-1.5 w-full overflow-hidden rounded-full bg-slate-100">
          <div
            className="h-full rounded-full bg-brand-500 transition-[width] duration-1000"
            style={{ width: `${Math.min(95, (seconds / 90) * 100)}%` }}
          />
        </div>
        <p className="flex items-center gap-2 text-xs text-slate-500">
          <Spinner className="size-3.5" /> {seconds}s
        </p>
      </div>
    );
  }

  if (status === "error") {
    return (
      <div className="mx-auto max-w-md px-6 py-24">
        <ErrorBox error={error} onRetry={retry} />
      </div>
    );
  }

  if (clinics.length === 0) {
    return (
      <div className="mx-auto max-w-md px-6 py-24 text-center text-sm text-slate-600">
        Nenhuma clínica cadastrada. Rode a API com o perfil <code className="font-mono">seed</code> para criar os dados
        de demonstração.
      </div>
    );
  }

  return null;
}

function useElapsedSeconds(running: boolean): number {
  const [seconds, setSeconds] = useState(0);
  useEffect(() => {
    if (!running) return;
    const started = Date.now();
    const id = window.setInterval(() => setSeconds(Math.floor((Date.now() - started) / 1000)), 500);
    return () => window.clearInterval(id);
  }, [running]);
  return seconds;
}

export function CenteredSpinner() {
  return (
    <div className="flex justify-center py-24 text-brand-600">
      <Spinner className="size-6" />
    </div>
  );
}
