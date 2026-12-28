"use client";

/** Ô tìm và các bộ lọc của trang Tài khoản. */
import { Search, X } from "lucide-react";
import type { AccountQuery } from "@/components/accounts/use-accounts";
import { Button } from "@/components/ui/button";
import { CONTROL_CLASS } from "@/components/ui/field";
import { cn } from "@/lib/utils";

export type FilterValues = Pick<AccountQuery, "isAdmin" | "status" | "fromDate" | "toDate">;

interface AccountFiltersProps {
  keyword: string;
  values: FilterValues;
  hasFilters: boolean;
  onKeywordChange: (keyword: string) => void;
  onChange: (values: Partial<FilterValues>) => void;
  onReset: () => void;
}

export function AccountFilters({
  keyword,
  values,
  hasFilters,
  onKeywordChange,
  onChange,
  onReset,
}: AccountFiltersProps) {
  return (
    <div className="grid grid-cols-2 items-end gap-3 border-b border-zinc-200 p-3 lg:flex lg:flex-wrap">
      <div className="relative col-span-2 lg:w-64">
        <Search
          className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-zinc-400"
          strokeWidth={1.75}
          aria-hidden
        />
        <input
          type="search"
          aria-label="Tìm theo tên hoặc số điện thoại"
          placeholder="Tìm tên, số điện thoại"
          value={keyword}
          onChange={(event) => onKeywordChange(event.target.value)}
          className={cn(CONTROL_CLASS, "w-full pl-9")}
        />
      </div>
      <select
        aria-label="Lọc theo loại tài khoản"
        value={values.isAdmin}
        onChange={(event) => onChange({ isAdmin: event.target.value })}
        className={cn(CONTROL_CLASS, "min-w-0")}
      >
        <option value="">Mọi loại tài khoản</option>
        <option value="true">Quản trị viên</option>
        <option value="false">Người bán</option>
      </select>
      <select
        aria-label="Lọc theo trạng thái"
        value={values.status}
        onChange={(event) => onChange({ status: event.target.value })}
        className={cn(CONTROL_CLASS, "min-w-0")}
      >
        <option value="">Mọi trạng thái</option>
        <option value="true">Đang hoạt động</option>
        <option value="false">Đã khóa</option>
      </select>
      <label className="min-w-0 text-sm text-zinc-600 lg:flex lg:items-center lg:gap-2">
        Tạo từ
        <input
          type="date"
          value={values.fromDate}
          max={values.toDate || undefined}
          onChange={(event) => onChange({ fromDate: event.target.value })}
          className={cn(CONTROL_CLASS, "w-full min-w-0 tabular-nums lg:w-40")}
        />
      </label>
      <label className="min-w-0 text-sm text-zinc-600 lg:flex lg:items-center lg:gap-2">
        đến
        <input
          type="date"
          value={values.toDate}
          min={values.fromDate || undefined}
          onChange={(event) => onChange({ toDate: event.target.value })}
          className={cn(CONTROL_CLASS, "w-full min-w-0 tabular-nums lg:w-40")}
        />
      </label>
      {hasFilters && (
        <Button variant="ghost" className="col-span-2 px-3" onClick={onReset}>
          <X className="size-4" strokeWidth={1.75} aria-hidden />
          Xóa bộ lọc
        </Button>
      )}
    </div>
  );
}
