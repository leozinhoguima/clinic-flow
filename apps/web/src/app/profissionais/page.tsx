import type { Metadata } from "next";

import { ProfessionalsView } from "@/components/professionals/professionals-view";

export const metadata: Metadata = { title: "Médicos & Profissionais" };

export default function ProfessionalsPage() {
  return <ProfessionalsView />;
}
