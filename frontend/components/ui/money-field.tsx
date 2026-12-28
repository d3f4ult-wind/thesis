"use client";

/**
 * Ô NHẬP TIỀN, dùng cho mọi chỗ gõ tiền trong app.
 *
 * - Vừa gõ vừa tự chấm hàng nghìn: gõ 1500000 thì hiện 1.500.000.
 * - Dưới ô có dòng chữ đọc số tiền ("Một triệu năm trăm nghìn đồng"), để gõ thừa hay thiếu số 0 là thấy ngay.
 * - Chỉ nhận chữ số, nên dán "1.500.000đ" vào cũng ra đúng số.
 *
 * Giá trị giữ ở dạng chuỗi chữ số ("1500000"). Chuỗi rỗng nghĩa là CHƯA NHẬP, khác với số 0.
 */
import { useId, useLayoutEffect, useRef } from "react";
import { CONTROL_CLASS } from "@/components/ui/field";
import { MAX_MONEY_DIGITS, moneyToWords } from "@/lib/money";
import { cn, formatNumber } from "@/lib/utils";

/**
 * Đang che thì hiện đúng 6 chấm. Không dùng ô kiểu mật khẩu, vì trình duyệt sẽ hỏi "lưu mật khẩu?" và số chấm
 * còn làm lộ giá có mấy chữ số.
 */
const MASK = "••••••";

/** Giữ lại chữ số, bỏ các số 0 thừa ở đầu: "007" -> "7", nhưng "0" vẫn là "0". */
function toDigits(value: string): string {
  return value.replace(/\D/g, "").replace(/^0+(?=\d)/, "").slice(0, MAX_MONEY_DIGITS);
}

interface MoneyInputProps {
  id?: string;
  "aria-label"?: string;
  "aria-describedby"?: string;
  value: string;
  isInvalid?: boolean;
  isMasked?: boolean;
  disabled?: boolean;
  placeholder?: string;
  className?: string;
  autoFocus?: boolean;
  onFocus?: () => void;
  onBlur?: () => void;
  onChange: (value: string) => void;
}

/** Riêng ô nhập, không có nhãn. Dùng trong bảng. */
export function MoneyInput({
  value,
  isInvalid = false,
  isMasked = false,
  className,
  autoFocus,
  onChange,
  ...props
}: MoneyInputProps) {
  const ref = useRef<HTMLInputElement>(null);
  // Số chữ số nằm bên phải con trỏ. Chấm hàng nghìn làm chuỗi dài ra, phải đặt lại con trỏ đúng chỗ đang gõ
  const digitsAfterCaret = useRef<number | null>(null);
  const text = value === "" ? "" : formatNumber(Number(value));

  useLayoutEffect(() => {
    const input = ref.current;
    if (digitsAfterCaret.current === null || !input || document.activeElement !== input) return;
    let position = text.length;
    let remaining = digitsAfterCaret.current;
    while (position > 0 && remaining > 0) {
      position -= 1;
      if (/\d/.test(text[position])) remaining -= 1;
    }
    input.setSelectionRange(position, position);
    digitsAfterCaret.current = null;
  }, [text]);

  return (
    <input
      ref={ref}
      type="text"
      inputMode="numeric"
      autoComplete="off"
      {...props}
      data-autofocus={autoFocus || undefined}
      aria-invalid={isInvalid}
      value={isMasked ? MASK : text}
      readOnly={isMasked}
      onChange={(event) => {
        const { value: next, selectionStart } = event.target;
        digitsAfterCaret.current = next.slice(selectionStart ?? next.length).replace(/\D/g, "").length;
        onChange(toDigits(next));
      }}
      className={cn(CONTROL_CLASS, "text-right tabular-nums", isInvalid && "border-rose-400", className)}
    />
  );
}

interface MoneyFieldProps extends Omit<MoneyInputProps, "id" | "aria-describedby"> {
  label: string;
  error?: string;
  /** Nút hoặc chữ nhỏ nằm cùng hàng với nhãn, ví dụ nút "Trả đủ". */
  action?: React.ReactNode;
}

export function MoneyField({ label, error, action, value, isMasked, ...props }: MoneyFieldProps) {
  const id = useId();
  return (
    <div className="space-y-1.5">
      <div className="flex min-h-6 items-center justify-between gap-2">
        <label htmlFor={id} className="text-sm font-medium text-zinc-900">
          {label}
        </label>
        {action}
      </div>
      <MoneyInput
        {...props}
        id={id}
        value={value}
        isMasked={isMasked}
        isInvalid={Boolean(error)}
        aria-describedby={`${id}-hint`}
        className="w-full"
      />
      <p id={`${id}-hint`} className={cn("min-h-4 text-right text-xs", error ? "text-rose-700" : "text-zinc-600")}>
        {error || (value !== "" && !isMasked ? moneyToWords(Number(value)) : "")}
      </p>
    </div>
  );
}
