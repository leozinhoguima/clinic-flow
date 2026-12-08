// Página provisória (Fase 1). A agenda completa chega na Fase 3.
export default function Home() {
  return (
    <main className="flex flex-1 flex-col items-center justify-center gap-3 bg-emerald-50 p-8 text-center">
      <h1 className="text-4xl font-semibold tracking-tight text-emerald-900">ClinicFlow</h1>
      <p className="max-w-md text-emerald-800">
        Agendamento de consultas e procedimentos para clínicas.
      </p>
      <p className="text-sm text-emerald-700/80">Ambiente de demonstração · dados fictícios</p>
    </main>
  );
}
