"use client";

/** Ô nhập số có dấu chấm hàng nghìn khi rời ô. Đặt decimals = 2 thì nhận số lẻ, gõ dấu chấm hay phẩy đều được. */
import { useState, type ComponentProps } from "react";
import { CONTROL_CLASS } from "@/components/ui/field";
import { cn, formatNumber } from "@/lib/utils";

interface NumberInputProps extends Omit<ComponentProps<"input">, "value" | "onChange" | "type"> {
  value: number;
  isSigned?: boolean;
  maxDigits?: number;
  decimals?: number;
  onChange: (value: number) => void;
}

export function NumberInput({
  value,
  isSigned = false,
  maxDigits = 15,
  decimals = 0,
  onChange,
  className,
  ...props
}: NumberInputProps) {
  const [text, setText] = useState<string | null>(null);
  return (
    <input
      autoComplete="off"
      inputMode={isSigned ? "text" : decimals > 0 ? "decimal" : "numeric"}
      {...props}
      value={text ?? formatNumber(value)}
      onFocus={(event) => {
        setText(value === 0 ? "" : String(value).replace(".", ","));
        const input = event.currentTarget;
        requestAnimationFrame(() => input.select());
      }}
      onBlur={() => setText(null)}
      onChange={(event) => {
        const [whole, ...rest] = decimals > 0 ? event.target.value.split(/[.,]/) : [event.target.value];
        const integer = whole.replace(/\D/g, "").slice(0, maxDigits);
        const fraction = rest.join("").replace(/\D/g, "").slice(0, decimals);
        const digits = rest.length > 0 ? `${integer || "0"},${fraction}` : integer;
        const isNegative = isSigned && event.target.value.trim().startsWith("-");
        setText(isNegative ? `-${digits}` : digits);
        const next = Number(`${integer || "0"}.${fraction || "0"}`);
        onChange(isNegative && next !== 0 ? -next : next);
      }}
      className={cn(CONTROL_CLASS, "text-right tabular-nums", className)}
    />
  );
}
