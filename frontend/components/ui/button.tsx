/**
 * NÚT BẤM dùng chung. loading = true thì hiện vòng xoay và không cho bấm nữa, để bấm hai lần không gửi hai yêu cầu.
 *
 * type mặc định là "button". HTML để trống thì hiểu là "submit", nút Đóng nằm trong form sẽ thành nút gửi form.
 */
import type { ComponentProps } from "react";
import { LoaderCircle } from "lucide-react";
import { cn } from "@/lib/utils";

const VARIANTS = {
  primary: "bg-yellow-400 font-semibold text-zinc-900 hover:bg-yellow-500",
  outline: "border border-zinc-200 bg-white font-medium text-zinc-900 hover:border-zinc-300 hover:bg-zinc-50",
  ghost: "font-medium text-zinc-600 hover:bg-zinc-100 hover:text-zinc-900",
  danger: "border border-rose-200 bg-rose-50 font-semibold text-rose-700 hover:bg-rose-100",
} as const;

const SIZES = {
  md: "h-10 px-4 text-sm",
  icon: "size-9",
} as const;

interface ButtonProps extends ComponentProps<"button"> {
  variant?: keyof typeof VARIANTS;
  size?: keyof typeof SIZES;
  loading?: boolean;
}

export function Button({
  variant = "primary",
  size = "md",
  loading = false,
  type = "button",
  disabled,
  className,
  children,
  ...props
}: ButtonProps) {
  return (
    <button
      type={type}
      disabled={disabled || loading}
      aria-busy={loading || undefined}
      className={cn(
        "inline-flex shrink-0 items-center justify-center gap-2 whitespace-nowrap rounded-lg transition-colors",
        "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500 focus-visible:ring-offset-1",
        "disabled:cursor-not-allowed disabled:opacity-50",
        VARIANTS[variant],
        SIZES[size],
        className,
      )}
      {...props}
    >
      {loading && <LoaderCircle className="size-4 animate-spin" strokeWidth={1.75} aria-hidden />}
      {children}
    </button>
  );
}
