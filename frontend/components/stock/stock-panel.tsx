"use client";

import { CircleAlert, Search, SearchX, Warehouse, type LucideIcon } from "lucide-react";
import type { StockQuery } from "@/components/stock/use-stock-query";
import { Button } from "@/components/ui/button";
import { CONTROL_CLASS } from "@/components/ui/field";
import { Pagination } from "@/components/ui/pagination";
import { Skeleton } from "@/components/ui/skeleton";
import { StateMessage } from "@/components/ui/state-message";
import { TABLE_CLASS } from "@/components/ui/table";
import { cn } from "@/lib/utils";
import type { PagedResponse } from "@/types/paging";

export const CELL_CLASS = "border-b border-zinc-200 px-3 py-2.5";
const HEAD_CLASS =
  "sticky top-0 z-10 whitespace-nowrap border-b border-zinc-200 bg-zinc-50 px-3 py-2.5 font-medium text-zinc-600";

export interface StockColumn {
  label: string;
  className?: string;
}

interface StockPanelProps<T> {
  label: string;
  searchLabel?: string;
  errorTitle?: string;
  emptyIcon?: LucideIcon;
  filters?: React.ReactNode;
  isFiltered?: boolean;
  onClearFilters?: () => void;
  query: StockQuery;
  result: { data: PagedResponse<T> | null; error: string; isLoading: boolean; reload: () => void };
  columns: StockColumn[];
  selectAll?: React.ReactNode;
  emptyTitle: string;
  emptyDescription: string;
  action?: React.ReactNode;
  renderRow: (item: T) => React.ReactNode;
}

export function StockPanel<T>({
  label,
  searchLabel = "Tìm tên hoặc mã",
  errorTitle = "Không tải được dữ liệu kho",
  emptyIcon = Warehouse,
  filters,
  isFiltered = false,
  onClearFilters,
  query,
  result: { data, error, isLoading, reload },
  columns,
  selectAll,
  emptyTitle,
  emptyDescription,
  action,
  renderRow,
}: StockPanelProps<T>) {
  const isEmpty = data?.items.length === 0 && !isLoading;

  return (
    <section
      aria-label={label}
      className="flex min-h-0 min-w-0 flex-col overflow-hidden rounded-xl border border-zinc-200 bg-white shadow-xs"
    >
      <div className="flex shrink-0 justify-between gap-2 border-b border-zinc-200 p-3">
        <div className="relative min-w-0 flex-1 lg:max-w-80">
          <Search
            className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-zinc-400"
            strokeWidth={1.75}
            aria-hidden
          />
          <input
            type="search"
            aria-label={searchLabel}
            placeholder={searchLabel}
            value={query.text}
            onChange={(event) => query.setText(event.target.value)}
            className={cn(CONTROL_CLASS, "w-full pl-9")}
          />
        </div>
        {action}
      </div>
      {filters}
      {error ? (
        <StateMessage
          icon={CircleAlert}
          title={errorTitle}
          description={error}
          action={<Button onClick={reload}>Thử lại</Button>}
        />
      ) : isEmpty && data.total_items > 0 ? (
        <StateMessage
          icon={SearchX}
          title="Trang này không còn dữ liệu"
          description="Danh sách đã thay đổi từ lần tải trước."
          action={<Button onClick={() => query.setPageIndex(1)}>Về trang đầu</Button>}
        />
      ) : isEmpty && (query.paging.keyword || isFiltered) ? (
        <StateMessage
          icon={SearchX}
          title="Không có kết quả phù hợp"
          description={isFiltered ? "Thử đổi từ khóa hoặc bộ lọc." : "Thử đổi từ khóa tìm kiếm."}
          action={
            <Button
              onClick={() => {
                query.setText("");
                onClearFilters?.();
              }}
            >
              {isFiltered ? "Xóa bộ lọc" : "Xóa từ khóa"}
            </Button>
          }
        />
      ) : isEmpty ? (
        <StateMessage icon={emptyIcon} title={emptyTitle} description={emptyDescription} action={action} />
      ) : (
        <>
          <div className="min-h-0 flex-1 overflow-auto">
            <table aria-busy={isLoading} className={TABLE_CLASS}>
              <thead>
                <tr>
                  {selectAll && (
                    <th scope="col" className={cn(HEAD_CLASS, "w-10")}>
                      {selectAll}
                    </th>
                  )}
                  {columns.map((column) => (
                    <th key={column.label} scope="col" className={cn(HEAD_CLASS, column.className)}>
                      {column.label}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody className={cn(data && isLoading && "opacity-50")}>
                {data
                  ? data.items.map(renderRow)
                  : Array.from({ length: 8 }, (_, index) => (
                      <tr key={index}>
                        {selectAll && (
                          <td className={cn(CELL_CLASS, "w-10")}>
                            <Skeleton className="size-4" />
                          </td>
                        )}
                        {columns.map((column) => (
                          <td key={column.label} className={CELL_CLASS}>
                            <Skeleton className="h-5 w-24" />
                          </td>
                        ))}
                      </tr>
                    ))}
              </tbody>
            </table>
          </div>
          {data && (
            <Pagination
              pageIndex={query.paging.page_index}
              pageSize={query.paging.page_size}
              totalItems={data.total_items}
              onPageChange={query.setPageIndex}
              onPageSizeChange={query.setPageSize}
            />
          )}
        </>
      )}
    </section>
  );
}
