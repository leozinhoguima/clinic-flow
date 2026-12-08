import { CircleAlert } from "lucide-react";

import { ApiError } from "@/lib/api/client";

/** Mostra a mensagem em português vinda da API (ProblemDetail). */
export function ErrorBox({ error, onRetry }: { error: unknown; onRetry?: () => void }) {
  const message =
    error instanceof ApiError
      ? error.message
      : "Algo deu errado. Tente novamente em instantes.";
  return (
    <div role="alert" className="flex items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-3 text-sm text-red-800">
      <CircleAlert aria-hidden className="mt-0.5 size-4 shrink-0" />
      <div className="flex-1">
        <p>{message}</p>
        {onRetry && (
          <button type="button" onClick={onRetry} className="mt-1 font-semibold underline underline-offset-2">
            Tentar de novo
          </button>
        )}
      </div>
    </div>
  );
}
