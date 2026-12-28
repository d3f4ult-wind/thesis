"use client";

/** Ô nhập mã PIN: chỉ nhận chữ số, tối đa 6 số, hiện thành chấm tròn, điện thoại tự bật bàn phím số. */
import type { ComponentProps } from "react";
import { TextField } from "@/components/ui/field";

interface PinFieldProps extends Omit<ComponentProps<typeof TextField>, "value" | "onChange" | "type"> {
  value: string;
  onChange: (value: string) => void;
}

export function PinField({ value, onChange, ...props }: PinFieldProps) {
  return (
    <TextField
      {...props}
      type="password"
      inputMode="numeric"
      autoComplete="off"
      maxLength={6}
      value={value}
      onChange={(event) => onChange(event.target.value.replace(/\D/g, "").slice(0, 6))}
      className="text-center text-lg tracking-[0.5em] tabular-nums"
    />
  );
}
