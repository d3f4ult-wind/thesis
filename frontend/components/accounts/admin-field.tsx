"use client";

/** Chọn loại tài khoản lúc tạo. Tạo xong thì không đổi được, vì hai loại dùng hai phần hoàn toàn khác nhau của app. */
import { useId } from "react";
import { cn } from "@/lib/utils";

const TYPES = [
  {
    isAdmin: false,
    label: "Người bán (chủ quán, nhân viên)",
    description: "Bán hàng, xem kho. Chủ hay nhân viên thì chọn ở trang Cửa hàng.",
  },
  {
    isAdmin: true,
    label: "Quản trị viên",
    description: "Tạo và khóa tài khoản, xem lỗi hệ thống. Không vào được cửa hàng, không xem được doanh thu.",
  },
];

interface AdminFieldProps {
  value: boolean;
  disabled?: boolean;
  onChange: (isAdmin: boolean) => void;
}

export function AdminField({ value, disabled = false, onChange }: AdminFieldProps) {
  const name = useId();
  return (
    <fieldset disabled={disabled} className="space-y-2">
      <legend className="mb-1.5 text-sm font-medium">Loại tài khoản</legend>
      {TYPES.map(({ isAdmin, label, description }) => (
        <label
          key={label}
          className={cn(
            "flex cursor-pointer items-start gap-3 rounded-lg border p-3",
            value === isAdmin ? "border-yellow-500 bg-yellow-50" : "border-zinc-200 hover:border-zinc-300",
          )}
        >
          <input
            type="radio"
            name={name}
            checked={value === isAdmin}
            onChange={() => onChange(isAdmin)}
            className="mt-0.5 size-4 accent-yellow-500 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-yellow-500"
          />
          <span>
            <span className="block text-sm font-medium">{label}</span>
            <span className="block text-sm text-zinc-600">{description}</span>
          </span>
        </label>
      ))}
    </fieldset>
  );
}
