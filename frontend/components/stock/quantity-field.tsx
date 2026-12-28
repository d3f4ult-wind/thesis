"use client";

/** Ô nhập số lượng có nhãn, nhận tối đa 2 số lẻ (2,5 m²). Giá trị giữ dạng chữ "2,5", rỗng là chưa nhập. */
import { useState, type ComponentProps } from "react";
import { TextField } from "@/components/ui/field";
import { parseQuantity, sanitizeQuantity } from "@/lib/stock";
import { formatNumber } from "@/lib/utils";

interface QuantityFieldProps extends Omit<ComponentProps<typeof TextField>, "value" | "onChange"> {
  value: string;
  onChange: (value: string) => void;
}

export function QuantityField({ value, onChange, ...props }: QuantityFieldProps) {
  const [isFocused, setIsFocused] = useState(false);
  const quantity = parseQuantity(value);
  return (
    <TextField
      autoComplete="off"
      inputMode="decimal"
      {...props}
      value={isFocused || quantity === null ? value : formatNumber(quantity)}
      onFocus={() => setIsFocused(true)}
      onBlur={() => setIsFocused(false)}
      onChange={(event) => onChange(sanitizeQuantity(event.target.value))}
      className="text-right tabular-nums"
    />
  );
}
