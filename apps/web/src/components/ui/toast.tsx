"use client";

import { CircleCheck } from "lucide-react";
import { useCallback, useEffect, useRef, useState } from "react";

/** Aviso temporário no canto da tela ("Agendamento criado"). */
export function useToast() {
  const [message, setMessage] = useState<string | null>(null);
  const timer = useRef<number | undefined>(undefined);
  const show = useCallback((text: string) => {
    window.clearTimeout(timer.current);
    setMessage(text);
    timer.current = window.setTimeout(() => setMessage(null), 4000);
  }, []);
  useEffect(() => () => window.clearTimeout(timer.current), []);
  return { message, show };
}

export function Toast({ message }: { message: string | null }) {
  if (!message) return null;
  return (
    <div
      role="status"
      className="fixed right-4 bottom-4 z-[60] flex items-center gap-2 rounded-xl bg-brand-900 px-4 py-3 text-sm font-medium text-white shadow-xl"
    >
      <CircleCheck aria-hidden className="size-4 text-brand-300" />
      {message}
    </div>
  );
}
