"use client";

import { useState, type ComponentProps } from "react";
import { TextField } from "@/components/ui/field";
import { parseQuantity, sanitizeQuantity } from "@/lib/stock";
import { formatNumber } from "@/lib/utils";

interface QuantityFieldProps extends Omit<ComponentProps<typeof TextField>, "value" | "onChange"> {
  value: string;
  isUnsigned?: boolean;
  onChange: (value: string) => void;
}

export function QuantityField({ value, isUnsigned = false, onChange, ...props }: QuantityFieldProps) {
  const [isFocused, setIsFocused] = useState(false);
  const quantity = parseQuantity(value);
  return (
    <TextField
      autoComplete="off"
      inputMode={isUnsigned ? "numeric" : "text"}
      {...props}
      value={isFocused || quantity === null ? value : formatNumber(quantity)}
      onFocus={() => setIsFocused(true)}
      onBlur={() => setIsFocused(false)}
      onChange={(event) => {
        const next = sanitizeQuantity(event.target.value);
        onChange(isUnsigned ? next.replace("-", "") : next);
      }}
      className="text-right tabular-nums"
    />
  );
}
