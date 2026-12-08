"use client";

import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { useState, type ReactNode } from "react";

import { ApiError } from "@/lib/api/client";

/**
 * Cliente do React Query. Quando a API não responde (ex.: servidor gratuito
 * "acordando"), as consultas tentam de novo com espera crescente, em vez de
 * mostrar erro logo de cara.
 */
function makeQueryClient() {
  return new QueryClient({
    defaultOptions: {
      queries: {
        staleTime: 20_000,
        refetchOnWindowFocus: false,
        retry: (failureCount, error) => {
          if (!(error instanceof ApiError)) return failureCount < 1;
          // Servidor dormindo/sem resposta: insiste por ~4 min (no plano gratuito do Render a
          // API leva 1 a 2 min para subir). Erro de regra (4xx): não adianta repetir.
          return error.isRetryable ? failureCount < 40 : error.status >= 500 && failureCount < 1;
        },
        retryDelay: (attempt) => Math.min(1000 * 2 ** attempt, 6000),
      },
      mutations: { retry: false },
    },
  });
}

export function Providers({ children }: { children: ReactNode }) {
  const [client] = useState(makeQueryClient);
  return <QueryClientProvider client={client}>{children}</QueryClientProvider>;
}
