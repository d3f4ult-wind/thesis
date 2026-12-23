"use client";

import { cn } from "@/lib/utils";

interface AdminFieldProps {
  value: boolean;
  disabled?: boolean;
  onChange: (isAdmin: boolean) => void;
}

export function AdminField({ value, disabled = false, onChange }: AdminFieldProps) {
  return (
    <label
      className={cn(
        "flex items-start gap-3 rounded-lg border p-3",
        value ? "border-yellow-500 bg-yellow-50" : "border-zinc-200",
        disabled ? "cursor-not-allowed opacity-70" : "cursor-pointer hover:border-zinc-300",
      )}
    >
      <input
        type="checkbox"
        checked={value}
        disabled={disabled}
        onChange={(event) => onChange(event.target.checked)}
        className="mt-0.5 size-4 accent-yellow-500 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-yellow-500"
      />
      <span>
        <span className="block text-sm font-medium">Quản trị viên</span>
        <span className="block text-sm text-zinc-600">Quản lý toàn bộ tài khoản và cửa hàng</span>
      </span>
    </label>
  );
}
