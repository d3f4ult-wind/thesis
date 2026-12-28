"use client";

/** Danh sách nhật ký có ô tìm, lọc loại, lọc ngày. Trang của chủ và trang của quản trị viên dùng chung. */
import { useEffect, useState } from "react";
import { CircleAlert, History, Search, SearchX } from "lucide-react";
import { HistoryTable } from "@/components/history/history-table";
import { Button } from "@/components/ui/button";
import { CONTROL_CLASS } from "@/components/ui/field";
import { Pagination } from "@/components/ui/pagination";
import { StateMessage } from "@/components/ui/state-message";
import { useQuery } from "@/lib/use-query";
import { cn } from "@/lib/utils";
import type { ActionHistory, HistoryField, HistoryType } from "@/types/history";
import type { PagedResponse, TableFilterRequest } from "@/types/paging";

const SEARCH_DELAY = 300;
const INITIAL_QUERY = { keyword: "", type: "", fromDate: "", toDate: "", pageIndex: 1, pageSize: 20 };

interface HistoryListProps {
  /** Tên của lần tải, khác nhau giữa các cửa hàng để không lẫn dữ liệu. */
  name: string;
  types: { value: HistoryType; label: string }[];
  isShopShown?: boolean;
  emptyDescription: string;
  onSearch: (body: TableFilterRequest<HistoryField>, signal: AbortSignal) => Promise<PagedResponse<ActionHistory>>;
}

export function HistoryList({ name, types, isShopShown, emptyDescription, onSearch }: HistoryListProps) {
  const [keyword, setKeyword] = useState("");
  const [query, setQuery] = useState(INITIAL_QUERY);
  const body: TableFilterRequest<HistoryField> = {
    keyword: query.keyword || undefined,
    from_date: query.fromDate || undefined,
    to_date: query.toDate || undefined,
    filters: query.type ? [{ name: "type", type: "EQUAL", value: query.type }] : [],
    sort: { name: "created_at", direction: "DESC" },
    page_index: query.pageIndex,
    page_size: query.pageSize,
  };
  const { data, error, isLoading, reload } = useQuery(`history:${name}:${JSON.stringify(body)}`, (signal) =>
    onSearch(body, signal),
  );

  useEffect(() => {
    const timer = window.setTimeout(() => {
      const next = keyword.trim();
      setQuery((current) => (current.keyword === next ? current : { ...current, keyword: next, pageIndex: 1 }));
    }, SEARCH_DELAY);
    return () => window.clearTimeout(timer);
  }, [keyword]);

  const isPastEnd = data !== null && data.items.length === 0 && data.total_items > 0;

  const hasFilters = Boolean(query.keyword || query.type || query.fromDate || query.toDate);

  function changeQuery(changes: Partial<typeof INITIAL_QUERY>) {
    setQuery((current) => ({ ...current, ...changes, pageIndex: 1 }));
  }

  function handleReset() {
    setKeyword("");
    setQuery((current) => ({ ...INITIAL_QUERY, pageSize: current.pageSize }));
  }

  return (
    <section
      aria-label="Danh sách thao tác"
      className="flex min-h-0 min-w-0 flex-col overflow-hidden rounded-xl border border-zinc-200 bg-white shadow-xs"
    >
      <div className="flex shrink-0 flex-wrap items-center gap-2 border-b border-zinc-200 p-3 text-sm">
        <div className="relative min-w-48 flex-1 lg:max-w-80">
          <Search
            className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-zinc-400"
            strokeWidth={1.75}
            aria-hidden
          />
          <input
            type="search"
            aria-label="Tìm theo người làm, thao tác hoặc nội dung"
            placeholder="Tìm người làm, nội dung"
            value={keyword}
            onChange={(event) => setKeyword(event.target.value)}
            className={cn(CONTROL_CLASS, "w-full pl-9")}
          />
        </div>
        <select
          aria-label="Loại thao tác"
          value={query.type}
          onChange={(event) => changeQuery({ type: event.target.value })}
          className={CONTROL_CLASS}
        >
          <option value="">Tất cả</option>
          {types.map(({ value, label }) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </select>
        <input
          type="date"
          aria-label="Từ ngày"
          max={query.toDate || undefined}
          value={query.fromDate}
          onChange={(event) => changeQuery({ fromDate: event.target.value })}
          className={CONTROL_CLASS}
        />
        <span className="text-zinc-600">đến</span>
        <input
          type="date"
          aria-label="Đến ngày"
          min={query.fromDate || undefined}
          value={query.toDate}
          onChange={(event) => changeQuery({ toDate: event.target.value })}
          className={CONTROL_CLASS}
        />
      </div>
      {error ? (
        <StateMessage
          icon={CircleAlert}
          title="Không tải được lịch sử"
          description={error}
          action={<Button onClick={reload}>Thử lại</Button>}
        />
      ) : data?.items.length === 0 && !isLoading ? (
        isPastEnd ? (
          <StateMessage
            icon={SearchX}
            title="Trang này không còn dữ liệu"
            description="Danh sách đã thay đổi từ lần tải trước."
            action={<Button onClick={() => setQuery((current) => ({ ...current, pageIndex: 1 }))}>Về trang đầu</Button>}
          />
        ) : hasFilters ? (
          <StateMessage
            icon={SearchX}
            title="Không có thao tác phù hợp"
            description="Thử đổi từ khóa, loại thao tác hoặc ngày."
            action={<Button onClick={handleReset}>Xóa bộ lọc</Button>}
          />
        ) : (
          <StateMessage
            icon={History}
            title="Chưa có thao tác nào"
            description={emptyDescription}
          />
        )
      ) : (
        <>
          <div className="min-h-0 flex-1 overflow-auto">
            <HistoryTable histories={data?.items ?? null} isLoading={isLoading} isShopShown={isShopShown} />
          </div>
          {data && (
            <Pagination
              pageIndex={query.pageIndex}
              pageSize={query.pageSize}
              totalItems={data.total_items}
              onPageChange={(pageIndex) => setQuery((current) => ({ ...current, pageIndex }))}
              onPageSizeChange={(pageSize) => setQuery((current) => ({ ...current, pageSize, pageIndex: 1 }))}
            />
          )}
        </>
      )}
    </section>
  );
}
