"use client";

/** Hàng nút chuyển trang dưới mỗi bảng: đang xem dòng mấy, đổi số dòng mỗi trang. */
import { ChevronLeft, ChevronRight } from "lucide-react";
import { Button } from "@/components/ui/button";
import { CONTROL_CLASS } from "@/components/ui/field";
import { cn } from "@/lib/utils";

interface PaginationProps {
  pageIndex: number;
  pageSize: number;
  totalItems: number;
  onPageChange: (pageIndex: number) => void;
  onPageSizeChange: (pageSize: number) => void;
}

export function Pagination({ pageIndex, pageSize, totalItems, onPageChange, onPageSizeChange }: PaginationProps) {
  const pageCount = Math.max(1, Math.ceil(totalItems / pageSize));
  const first = Math.min((pageIndex - 1) * pageSize + 1, totalItems);
  const last = Math.min(pageIndex * pageSize, totalItems);

  return (
    <div className="flex flex-wrap items-center justify-between gap-3 border-t border-zinc-200 p-3 text-sm tabular-nums text-zinc-600">
      <span>
        {first}–{last} trong {totalItems}
      </span>
      <div className="flex items-center gap-2">
        <select
          aria-label="Số dòng mỗi trang"
          value={pageSize}
          onChange={(event) => onPageSizeChange(Number(event.target.value))}
          className={cn(CONTROL_CLASS, "h-9")}
        >
          {[20, 50, 100].map((size) => (
            <option key={size} value={size}>
              {size} dòng
            </option>
          ))}
        </select>
        <Button
          variant="outline"
          size="icon"
          aria-label="Trang trước"
          disabled={pageIndex <= 1}
          onClick={() => onPageChange(pageIndex - 1)}
        >
          <ChevronLeft className="size-4" strokeWidth={1.75} aria-hidden />
        </Button>
        <span className="whitespace-nowrap">
          {pageIndex} / {pageCount}
        </span>
        <Button
          variant="outline"
          size="icon"
          aria-label="Trang sau"
          disabled={pageIndex >= pageCount}
          onClick={() => onPageChange(pageIndex + 1)}
        >
          <ChevronRight className="size-4" strokeWidth={1.75} aria-hidden />
        </Button>
      </div>
    </div>
  );
}
