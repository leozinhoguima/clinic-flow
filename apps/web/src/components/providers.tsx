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
        retry: (failureCount, error) =>
          error instanceof ApiError && error.isRetryable ? failureCount < 12 : failureCount < 1,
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
