"use client";

/** Ô giảm giá, bấm nút "đ" hoặc "%" để chọn gõ theo số tiền hay phần trăm. Đổi qua lại thì số tự quy đổi. */
import { NumberInput } from "@/components/ui/number-input";
import { toDiscount, toPercent, type Discount } from "@/lib/sales";
import { cn } from "@/lib/utils";

interface DiscountInputProps {
  id?: string;
  label: string;
  value: Discount;
  base: number;
  isInvalid?: boolean;
  disabled?: boolean;
  className?: string;
  onChange: (value: Discount) => void;
}

export function DiscountInput({
  id,
  label,
  value,
  base,
  isInvalid = false,
  disabled = false,
  className,
  onChange,
}: DiscountInputProps) {
  const isPercent = value.discountPercent !== null;
  const discount = toDiscount(value, base);

  function handleUnitChange(nextIsPercent: boolean) {
    if (nextIsPercent === isPercent) return;
    onChange({ discount, discountPercent: nextIsPercent ? toPercent(discount, base) : null });
  }

  return (
    <div className="inline-flex gap-1">
      <NumberInput
        key={isPercent ? "percent" : "amount"}
        id={id}
        aria-label={label}
        aria-invalid={isInvalid}
        disabled={disabled}
        maxDigits={isPercent ? 3 : 13}
        decimals={isPercent ? 2 : 0}
        value={value.discountPercent ?? value.discount}
        onChange={(next) =>
          onChange(
            isPercent ? { discount: 0, discountPercent: Math.min(100, next) } : { discount: next, discountPercent: null },
          )
        }
        className={className}
      />
      <div role="group" aria-label={`Đơn vị ${label}`} className="flex overflow-hidden rounded-lg border border-zinc-200">
        {[false, true].map((unitIsPercent) => {
          const isSelected = unitIsPercent === isPercent;
          return (
            <button
              key={String(unitIsPercent)}
              type="button"
              disabled={disabled}
              aria-pressed={isSelected}
              aria-label={`${label} theo ${unitIsPercent ? "phần trăm" : "số tiền"}`}
              onClick={() => handleUnitChange(unitIsPercent)}
              className={cn(
                "w-8 text-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-yellow-500 disabled:cursor-not-allowed",
                unitIsPercent && "border-l border-zinc-200",
                isSelected
                  ? "bg-yellow-100/70 font-medium text-yellow-800"
                  : "bg-white text-zinc-600 hover:bg-zinc-50",
              )}
            >
              {unitIsPercent ? "%" : "đ"}
            </button>
          );
        })}
      </div>
    </div>
  );
}
