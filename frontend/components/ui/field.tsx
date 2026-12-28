"use client";

/**
 * CÁC Ô NHẬP có nhãn: chữ, danh sách chọn, đoạn văn. Câu lỗi hiện ngay dưới ô.
 *
 * useId sinh mã để nối nhãn với ô (bấm vào chữ là nhảy vào ô) và nối ô với câu lỗi của nó.
 */
import { useId, useState, type ComponentProps } from "react";
import { Eye, EyeOff } from "lucide-react";
import { cn } from "@/lib/utils";

export const CONTROL_CLASS =
  "h-10 rounded-lg border border-zinc-200 bg-white px-3 text-base text-zinc-900 placeholder:text-zinc-400 hover:border-zinc-300 focus:border-yellow-500 focus:outline-none focus:ring-2 focus:ring-yellow-400/50 disabled:cursor-not-allowed disabled:bg-zinc-50 disabled:text-zinc-600 sm:text-sm";

interface TextFieldProps extends ComponentProps<"input"> {
  label: string;
  error?: string;
}

export function TextField({ label, error, type = "text", className, ...props }: TextFieldProps) {
  const id = useId();
  const [isVisible, setIsVisible] = useState(false);
  const isPassword = type === "password";
  const Icon = isVisible ? EyeOff : Eye;

  return (
    <div className="space-y-1.5">
      <label htmlFor={id} className="block text-sm font-medium text-zinc-900">
        {label}
      </label>
      <div className="relative">
        <input
          id={id}
          type={isPassword && isVisible ? "text" : type}
          aria-invalid={Boolean(error)}
          aria-describedby={error ? `${id}-error` : undefined}
          className={cn(CONTROL_CLASS, "w-full", isPassword && "pr-11", error && "border-rose-400", className)}
          {...props}
        />
        {isPassword && (
          <button
            type="button"
            onClick={() => setIsVisible((value) => !value)}
            aria-label={isVisible ? "Ẩn mật khẩu" : "Hiện mật khẩu"}
            className="absolute inset-y-0 right-0 flex w-11 items-center justify-center rounded-lg text-zinc-600 hover:text-zinc-900 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
          >
            <Icon className="size-4" strokeWidth={1.75} aria-hidden />
          </button>
        )}
      </div>
      {error && (
        <p id={`${id}-error`} className="text-sm text-rose-700">
          {error}
        </p>
      )}
    </div>
  );
}

interface SelectFieldProps extends ComponentProps<"select"> {
  label: string;
}

export function SelectField({ label, className, children, ...props }: SelectFieldProps) {
  const id = useId();
  return (
    <div className="space-y-1.5">
      <label htmlFor={id} className="block text-sm font-medium text-zinc-900">
        {label}
      </label>
      <select id={id} className={cn(CONTROL_CLASS, "w-full", className)} {...props}>
        {children}
      </select>
    </div>
  );
}

interface TextAreaFieldProps extends ComponentProps<"textarea"> {
  label: string;
}

export function TextAreaField({ label, className, ...props }: TextAreaFieldProps) {
  const id = useId();
  return (
    <div className="space-y-1.5">
      <label htmlFor={id} className="block text-sm font-medium text-zinc-900">
        {label}
      </label>
      <textarea id={id} className={cn(CONTROL_CLASS, "block h-auto w-full py-2", className)} {...props} />
    </div>
  );
}

export function FormError({ message }: { message: string }) {
  if (!message) return null;
  return (
    <p role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-sm text-rose-700">
      {message}
    </p>
  );
}
