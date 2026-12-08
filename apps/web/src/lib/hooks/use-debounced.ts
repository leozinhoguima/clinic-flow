"use client";

import { useEffect, useState } from "react";

/** Devolve o valor só depois de {@code delay} ms sem mudanças (para buscas enquanto digita). */
export function useDebounced<T>(value: T, delay = 300): T {
  const [debounced, setDebounced] = useState(value);
  useEffect(() => {
    const id = window.setTimeout(() => setDebounced(value), delay);
    return () => window.clearTimeout(id);
  }, [value, delay]);
  return debounced;
}
