"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { CircleAlert, History, Search, SearchX, Trash2 } from "lucide-react";
import { HISTORY_TYPES } from "@/components/history/history-format";
import { HistoryTable } from "@/components/history/history-table";
import { useShop } from "@/components/shops/shop-context";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { CONTROL_CLASS } from "@/components/ui/field";
import { Pagination } from "@/components/ui/pagination";
import { StateMessage } from "@/components/ui/state-message";
import { useToast } from "@/components/ui/toast";
import { deleteHistory, searchHistory } from "@/lib/history";
import { useQuery } from "@/lib/use-query";
import { cn } from "@/lib/utils";
import type { HistoryField } from "@/types/history";
import type { TableFilterRequest } from "@/types/paging";

const SEARCH_DELAY = 300;
const INITIAL_QUERY = { keyword: "", type: "", pageIndex: 1, pageSize: 20 };

export function HistoryView() {
  const { shop } = useShop();
  const showToast = useToast();
  const [keyword, setKeyword] = useState("");
  const [query, setQuery] = useState(INITIAL_QUERY);
  const [selection, setSelection] = useState<{ scope: string; ids: string[] }>({ scope: "", ids: [] });
  const [isDeleting, setIsDeleting] = useState(false);
  const body: TableFilterRequest<HistoryField> = {
    keyword: query.keyword || undefined,
    filters: query.type ? [{ name: "type", type: "EQUAL", value: query.type }] : [],
    sort: { name: "created_at", direction: "DESC" },
    page_index: query.pageIndex,
    page_size: query.pageSize,
  };
  const scope = `history:${shop.id}:${JSON.stringify(body)}`;
  const { data, error, isLoading, reload } = useQuery(scope, (signal) =>
    searchHistory(shop.id, body, signal),
  );

  useEffect(() => {
    const timer = window.setTimeout(() => {
      const next = keyword.trim();
      setQuery((current) => (current.keyword === next ? current : { ...current, keyword: next, pageIndex: 1 }));
    }, SEARCH_DELAY);
    return () => window.clearTimeout(timer);
  }, [keyword]);

  const selectedIds = (data?.items ?? [])
    .map((history) => history.id)
    .filter((id) => selection.scope === scope && selection.ids.includes(id));
  const isPastEnd = data !== null && data.items.length === 0 && data.total_items > 0;

  async function handleDelete() {
    await deleteHistory(shop.id, selectedIds);
    setIsDeleting(false);
    showToast(`Đã xóa ${selectedIds.length} dòng lịch sử.`);
    if (selectedIds.length === data?.items.length && query.pageIndex > 1) {
      setQuery((current) => ({ ...current, pageIndex: current.pageIndex - 1 }));
    }
    reload();
  }

  function handleReset() {
    setKeyword("");
    setQuery((current) => ({ ...INITIAL_QUERY, pageSize: current.pageSize }));
  }

  return (
    <div className="flex min-h-full flex-col gap-4 lg:h-full">
      <div className="shrink-0">
        <nav aria-label="Đường dẫn" className="text-sm text-zinc-600">
          <Link
            href={`/shops/${shop.id}/settings`}
            className="rounded hover:text-zinc-900 hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
          >
            Nhiều hơn
          </Link>
        </nav>
        <h1 className="text-xl font-semibold">Lịch sử thao tác</h1>
      </div>

      <section
        aria-label="Danh sách thao tác"
        className="flex min-h-0 min-w-0 flex-col overflow-hidden rounded-xl border border-zinc-200 bg-white shadow-xs"
      >
        <div className="flex shrink-0 gap-2 border-b border-zinc-200 p-3">
          <div className="relative min-w-0 flex-1 lg:max-w-80">
            <Search
              className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-zinc-400"
              strokeWidth={1.75}
              aria-hidden
            />
            <input
              type="search"
              aria-label="Tìm theo tên, số điện thoại, thao tác hoặc nội dung"
              placeholder="Tìm tài khoản, nội dung"
              value={keyword}
              onChange={(event) => setKeyword(event.target.value)}
              className={cn(CONTROL_CLASS, "w-full pl-9")}
            />
          </div>
          <select
            aria-label="Loại thao tác"
            value={query.type}
            onChange={(event) => setQuery((current) => ({ ...current, type: event.target.value, pageIndex: 1 }))}
            className={CONTROL_CLASS}
          >
            <option value="">Tất cả</option>
            {HISTORY_TYPES.map(({ value, label }) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </select>
          {!error && selectedIds.length > 0 && (
            <Button
              variant="danger"
              className="ml-auto shrink-0"
              disabled={isLoading}
              onClick={() => setIsDeleting(true)}
            >
              <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
              Xóa đã chọn ({selectedIds.length})
            </Button>
          )}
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
          ) : query.keyword || query.type ? (
            <StateMessage
              icon={SearchX}
              title="Không có thao tác phù hợp"
              description="Thử đổi từ khóa hoặc loại thao tác."
              action={<Button onClick={handleReset}>Xóa bộ lọc</Button>}
            />
          ) : (
            <StateMessage
              icon={History}
              title="Chưa có thao tác nào"
              description="Các thay đổi về sản phẩm, kho và cửa hàng sẽ hiện ở đây."
            />
          )
        ) : (
          <>
            <div className="min-h-0 flex-1 overflow-auto">
              <HistoryTable
                histories={data?.items ?? null}
                isLoading={isLoading}
                selectedIds={selectedIds}
                onSelect={(ids) => setSelection({ scope, ids })}
              />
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

      {isDeleting && (
        <ConfirmDialog
          title="Xóa lịch sử"
          description={`Xóa vĩnh viễn ${selectedIds.length} dòng lịch sử đã chọn? Thao tác này không thể hoàn tác.`}
          confirmLabel="Xóa lịch sử"
          isDangerous
          onConfirm={handleDelete}
          onClose={() => setIsDeleting(false)}
        />
      )}
    </div>
  );
}
