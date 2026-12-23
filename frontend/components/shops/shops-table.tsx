"use client";

import { ArrowDown, ArrowUp, ChevronsUpDown } from "lucide-react";
import { Skeleton } from "@/components/ui/skeleton";
import { cn, formatDateTime } from "@/lib/utils";
import type { SortItem } from "@/types/paging";
import type { AdminShopField, Shop } from "@/types/warehouse";

const COLUMNS: { field: AdminShopField; label: string; className?: string }[] = [
  { field: "name", label: "Tên cửa hàng" },
  { field: "owner_phone", label: "Chủ cửa hàng" },
  { field: "created_at", label: "Ngày tạo", className: "hidden md:table-cell" },
  { field: "updated_at", label: "Cập nhật", className: "hidden xl:table-cell" },
];

const HEAD_CLASS = "sticky top-0 z-10 border-b border-zinc-200 bg-zinc-50 px-3 py-2.5 font-medium text-zinc-600";
const CELL_CLASS = "border-b border-zinc-200 px-3 py-2.5";

interface ShopsTableProps {
  shops: Shop[] | null;
  isLoading: boolean;
  sort: SortItem<AdminShopField>;
  onSort: (field: AdminShopField) => void;
}

export function ShopsTable({ shops, isLoading, sort, onSort }: ShopsTableProps) {
  return (
    <table aria-busy={isLoading} className="w-full border-separate border-spacing-0 text-left text-sm">
      <thead>
        <tr>
          {COLUMNS.map(({ field, label, className }) => {
            const isSorted = sort.name === field;
            const Icon = !isSorted ? ChevronsUpDown : sort.direction === "ASC" ? ArrowUp : ArrowDown;
            return (
              <th
                key={field}
                scope="col"
                aria-sort={isSorted ? (sort.direction === "ASC" ? "ascending" : "descending") : undefined}
                className={cn(HEAD_CLASS, className)}
              >
                <button
                  type="button"
                  onClick={() => onSort(field)}
                  className="inline-flex items-center gap-1 whitespace-nowrap rounded hover:text-zinc-900 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
                >
                  {label}
                  <Icon className={cn("size-3.5", isSorted && "text-amber-700")} strokeWidth={1.75} aria-hidden />
                </button>
              </th>
            );
          })}
        </tr>
      </thead>
      <tbody className={cn(shops && isLoading && "opacity-50")}>
        {shops === null
          ? Array.from({ length: 8 }, (_, index) => (
              <tr key={index}>
                {COLUMNS.map(({ field, className }) => (
                  <td key={field} className={cn(CELL_CLASS, className)}>
                    <Skeleton className="h-5 w-28" />
                  </td>
                ))}
              </tr>
            ))
          : shops.map((shop) => (
              <tr key={shop.id} className="hover:bg-zinc-50">
                <td className={cn(CELL_CLASS, "break-words font-medium")}>{shop.name}</td>
                <td className={cn(CELL_CLASS, "whitespace-nowrap tabular-nums")}>{shop.owner_phone}</td>
                <td className={cn(CELL_CLASS, "hidden whitespace-nowrap tabular-nums text-zinc-600 md:table-cell")}>
                  {formatDateTime(shop.created_at)}
                </td>
                <td className={cn(CELL_CLASS, "hidden whitespace-nowrap tabular-nums text-zinc-600 xl:table-cell")}>
                  {formatDateTime(shop.updated_at)}
                </td>
              </tr>
            ))}
      </tbody>
    </table>
  );
}
