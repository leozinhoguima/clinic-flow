import type { Metadata } from "next";
import { Plus_Jakarta_Sans } from "next/font/google";

import { AppShell } from "@/components/layout/app-shell";
import { ClinicProvider } from "@/components/clinic-context";
import { Providers } from "@/components/providers";

import "./globals.css";

const jakarta = Plus_Jakarta_Sans({
  variable: "--font-jakarta",
  subsets: ["latin"],
});

export const metadata: Metadata = {
  title: { default: "ClinicFlow", template: "%s · ClinicFlow" },
  description: "Agendamento de consultas e procedimentos para clínicas. Ambiente de demonstração com dados fictícios.",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="pt-BR" className={`${jakarta.variable} h-full antialiased`}>
      <body className="min-h-full font-sans">
        <Providers>
          <ClinicProvider>
            <AppShell>{children}</AppShell>
          </ClinicProvider>
        </Providers>
      </body>
    </html>
  );
}
