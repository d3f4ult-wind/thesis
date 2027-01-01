"use client";

import { Trash2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { hasRole, SHOP_ROLES, toggleRole } from "@/lib/roles";

interface ShopAccountRowProps {
  name: string;
  phone: string;
  roleCode: string;
  disabled: boolean;
  children?: React.ReactNode;
  onRoleChange: (roleCode: string) => void;
  onRemove: () => void;
}

export function ShopAccountRow({
  name,
  phone,
  roleCode,
  disabled,
  children,
  onRoleChange,
  onRemove,
}: ShopAccountRowProps) {
  return (
    <li className="flex items-center gap-2 py-2.5">
      <div className="min-w-0 flex-1 space-y-1.5">
        <div className="flex flex-wrap items-center gap-1.5 text-sm font-medium tabular-nums">
          <span className="min-w-0 break-words">{name}</span>
          <span className="font-normal text-zinc-600">({phone})</span>
          {children}
        </div>
        <fieldset disabled={disabled} className="flex flex-wrap gap-x-4 gap-y-1">
          <legend className="sr-only">Vai trò của {name}</legend>
          {SHOP_ROLES.map(({ index, label }) => (
            <label key={index} className="flex cursor-pointer items-center gap-2 text-sm text-zinc-600">
              <input
                type="checkbox"
                checked={hasRole(roleCode, index)}
                onChange={() => onRoleChange(toggleRole(roleCode, index))}
                className="size-4 accent-yellow-500 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-yellow-500"
              />
              {label}
            </label>
          ))}
        </fieldset>
      </div>
      <Button
        variant="ghost"
        size="icon"
        disabled={disabled}
        title="Xóa khỏi cửa hàng"
        aria-label={`Xóa ${name} khỏi cửa hàng`}
        className="hover:bg-rose-50 hover:text-rose-700"
        onClick={onRemove}
      >
        <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
      </Button>
    </li>
  );
}
