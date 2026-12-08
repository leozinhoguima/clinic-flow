import { ClipboardList } from "lucide-react";
import type { Metadata } from "next";

export const metadata: Metadata = { title: "Prontuário" };

export default function MedicalRecordPage() {
  return (
    <div className="mx-auto flex max-w-lg flex-col items-center gap-4 py-20 text-center">
      <span className="inline-flex size-14 items-center justify-center rounded-2xl bg-brand-50 text-brand-600">
        <ClipboardList aria-hidden className="size-7" />
      </span>
      <h1 className="text-2xl font-bold text-slate-900">Prontuário eletrônico</h1>
      <p className="text-sm text-slate-600">
        Em breve. O foco desta versão é a agenda: disponibilidade, conflitos, fusos horários e o ciclo de vida das
        consultas. Prontuário envolve requisitos próprios (assinatura, sigilo, LGPD) e fica para uma próxima etapa.
      </p>
    </div>
  );
}
