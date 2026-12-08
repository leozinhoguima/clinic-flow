"use client";

import { useSearchParams } from "next/navigation";

import { PatientsView } from "./patients-view";

/**
 * A busca do topo chega como ?q=. Ler a URL (useSearchParams) exige um
 * <Suspense> em volta com Cache Components ligado. A "key" recria a tela quando
 * uma nova busca chega pela URL.
 */
export function PatientsFromUrl() {
  const params = useSearchParams();
  const q = params.get("q") ?? "";
  return <PatientsView key={q} initialQuery={q} openNew={params.get("novo") === "1"} />;
}
