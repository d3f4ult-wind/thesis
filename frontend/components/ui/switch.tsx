/** Công tắc bật tắt. */
import { cn } from "@/lib/utils";

interface SwitchProps {
  label: string;
  checked: boolean;
  disabled?: boolean;
  onChange: (checked: boolean) => void;
}

export function Switch({ label, checked, disabled = false, onChange }: SwitchProps) {
  return (
    <button
      type="button"
      role="switch"
      aria-label={label}
      aria-checked={checked}
      disabled={disabled}
      onClick={() => onChange(!checked)}
      className={cn(
        "inline-flex h-6 w-11 shrink-0 items-center rounded-full p-0.5 align-middle transition-colors",
        "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500 focus-visible:ring-offset-1",
        "disabled:cursor-not-allowed disabled:opacity-50",
        checked ? "bg-yellow-400" : "bg-zinc-300",
      )}
    >
      <span
        className={cn("size-5 rounded-full bg-white shadow-sm transition-transform", checked && "translate-x-5")}
        aria-hidden
      />
    </button>
  );
}
