import { cn, initials } from "@/lib/format";

/** Avatar com iniciais (sem fotos: os profissionais são fictícios). */
export function Avatar({ name, size = "md", online }: { name: string; size?: "sm" | "md" | "lg"; online?: boolean }) {
  const sizes = { sm: "size-8 text-xs", md: "size-11 text-sm", lg: "size-14 text-base" };
  return (
    <span className="relative inline-flex shrink-0">
      <span
        aria-hidden
        className={cn(
          "inline-flex items-center justify-center rounded-2xl bg-gradient-to-br from-brand-100 to-brand-200 font-semibold text-brand-800",
          sizes[size],
        )}
      >
        {initials(name)}
      </span>
      {online !== undefined && (
        <span
          className={cn(
            "absolute -right-0.5 -bottom-0.5 size-3 rounded-full ring-2 ring-white",
            online ? "bg-brand-500" : "bg-slate-300",
          )}
          title={online ? "Em atendimento agora" : "Fora do horário"}
        />
      )}
    </span>
  );
}
