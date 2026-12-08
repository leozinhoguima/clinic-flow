import type { Metadata } from "next";

import { CatalogView } from "@/components/catalog/catalog-view";

export const metadata: Metadata = { title: "Especialidades & Serviços" };

export default function SpecialtiesPage() {
  return <CatalogView />;
}
