"use client";

/** Một người trong cửa hàng: tên, số điện thoại và vai trò. Mỗi người chỉ là chủ hoặc nhân viên, không có vai trò khác. */
import { Trash2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { DEFAULT_ROLE_CODE, isManagerCode, MANAGER_ROLE_CODE, SHOP_ROLES } from "@/lib/roles";
import { CONTROL_CLASS } from "@/components/ui/field";
import { cn } from "@/lib/utils";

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
  const role = isManagerCode(roleCode) ? SHOP_ROLES[0] : SHOP_ROLES[1];
  return (
    <li className="space-y-1.5 py-2.5">
      <div className="flex items-center gap-2">
        <div className="min-w-0 flex-1 text-sm">
          <div className="flex flex-wrap items-center gap-1.5 font-medium">
            <span className="break-words">{name}</span>
            {children}
          </div>
          <div className="tabular-nums text-zinc-600">{phone}</div>
        </div>
        <select
          aria-label={`Vai trò của ${name}`}
          disabled={disabled}
          value={isManagerCode(roleCode) ? MANAGER_ROLE_CODE : DEFAULT_ROLE_CODE}
          onChange={(event) => onRoleChange(event.target.value)}
          className={cn(CONTROL_CLASS, "h-9 px-2")}
        >
          <option value={MANAGER_ROLE_CODE}>{SHOP_ROLES[0].label}</option>
          <option value={DEFAULT_ROLE_CODE}>{SHOP_ROLES[1].label}</option>
        </select>
        <Button
          variant="ghost"
          size="icon"
          disabled={disabled}
          title="Bỏ khỏi cửa hàng"
          aria-label={`Bỏ ${name} khỏi cửa hàng`}
          className="hover:bg-rose-50 hover:text-rose-700"
          onClick={onRemove}
        >
          <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
        </Button>
      </div>
      <p className="text-xs text-zinc-600">{role.description}</p>
    </li>
  );
}
