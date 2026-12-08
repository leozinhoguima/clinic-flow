import type { Metadata } from "next";
import { Suspense } from "react";

import { CenteredSpinner } from "@/components/layout/server-wake-gate";
import { PatientsFromUrl } from "@/components/patients/patients-from-url";

export const metadata: Metadata = { title: "Pacientes" };

export default function PatientsPage() {
  return (
    <Suspense fallback={<CenteredSpinner />}>
      <PatientsFromUrl />
    </Suspense>
  );
}
