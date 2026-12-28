"use client";

/** TRANG CỬA HÀNG của quản trị viên: tạo cửa hàng, chọn ai là chủ, ai là nhân viên. Không xem được bán hàng của họ. */
import { useEffect, useState } from "react";
import { CircleAlert, Plus, Search, SearchX, Store } from "lucide-react";
import { DeleteShopDialog } from "@/components/shops/delete-shop-dialog";
import { ShopFormSheet } from "@/components/shops/shop-form-sheet";
import { ShopsTable } from "@/components/shops/shops-table";
import { Button } from "@/components/ui/button";
import { CONTROL_CLASS } from "@/components/ui/field";
import { Pagination } from "@/components/ui/pagination";
import { StateMessage } from "@/components/ui/state-message";
import { useToast } from "@/components/ui/toast";
import { deleteShop, searchAllShops } from "@/lib/shops";
import { useQuery } from "@/lib/use-query";
import { cn } from "@/lib/utils";
import type { TableFilterRequest } from "@/types/paging";
import type { Shop, ShopField } from "@/types/warehouse";

const SEARCH_DELAY = 300;
const INITIAL_QUERY = {
  keyword: "",
  sort: { name: "created_at" as ShopField, direction: "DESC" as "ASC" | "DESC" },
  pageIndex: 1,
  pageSize: 20,
};

export function AdminShopsView() {
  const showToast = useToast();
  const [query, setQuery] = useState(INITIAL_QUERY);
  const [keyword, setKeyword] = useState("");
  const [isCreating, setIsCreating] = useState(false);
  const [editingShop, setEditingShop] = useState<Shop | null>(null);
  const [deletingShop, setDeletingShop] = useState<Shop | null>(null);
  const body: TableFilterRequest<ShopField> = {
    keyword: query.keyword || undefined,
    filters: [],
    sort: query.sort,
    page_index: query.pageIndex,
    page_size: query.pageSize,
  };
  const { data, error, isLoading, reload } = useQuery(JSON.stringify(body), (signal) => searchAllShops(body, signal));

  useEffect(() => {
    const timer = window.setTimeout(() => {
      const next = keyword.trim();
      setQuery((current) => (current.keyword === next ? current : { ...current, keyword: next, pageIndex: 1 }));
    }, SEARCH_DELAY);
    return () => window.clearTimeout(timer);
  }, [keyword]);

  function handleReset() {
    setKeyword("");
    setQuery((current) => ({ ...current, keyword: "", pageIndex: 1 }));
  }

  function handleSort(field: ShopField) {
    setQuery((current) => ({
      ...current,
      pageIndex: 1,
      sort: {
        name: field,
        direction: current.sort.name === field && current.sort.direction === "ASC" ? "DESC" : "ASC",
      },
    }));
  }

  async function handleDelete(shop: Shop) {
    await deleteShop(shop.id);
    setDeletingShop(null);
    if (data?.items.length === 1 && query.pageIndex > 1) {
      setQuery((current) => ({ ...current, pageIndex: current.pageIndex - 1 }));
    }
    showToast(`Đã xóa cửa hàng ${shop.name}.`);
    reload();
  }

  const createButton = (
    <Button onClick={() => setIsCreating(true)}>
      <Plus className="size-4" strokeWidth={1.75} aria-hidden />
      Thêm cửa hàng
    </Button>
  );

  const isPastEnd = data !== null && data.items.length === 0 && data.total_items > 0;

  return (
    <div className="flex min-h-full flex-col gap-4 lg:h-full">
      <div className="flex shrink-0 items-center justify-between gap-3">
        <h1 className="text-xl font-semibold">Cửa hàng</h1>
        {createButton}
      </div>

      <section
        aria-label="Danh sách cửa hàng"
        className="flex min-h-0 flex-col overflow-hidden rounded-xl border border-zinc-200 bg-white shadow-xs"
      >
        <div className="shrink-0 border-b border-zinc-200 p-3">
          <div className="relative lg:max-w-80">
            <Search
              className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-zinc-400"
              strokeWidth={1.75}
              aria-hidden
            />
            <input
              type="search"
              aria-label="Tìm theo tên cửa hàng"
              placeholder="Tìm tên cửa hàng"
              value={keyword}
              onChange={(event) => setKeyword(event.target.value)}
              className={cn(CONTROL_CLASS, "w-full pl-9")}
            />
          </div>
        </div>
        {error ? (
          <StateMessage
            icon={CircleAlert}
            title="Không tải được danh sách"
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
          ) : query.keyword ? (
            <StateMessage
              icon={SearchX}
              title="Không có cửa hàng phù hợp"
              description="Thử tìm bằng tên khác."
              action={<Button onClick={handleReset}>Xóa tìm kiếm</Button>}
            />
          ) : (
            <StateMessage
              icon={Store}
              title="Chưa có cửa hàng nào"
              description="Thêm cửa hàng đầu tiên để bắt đầu."
              action={createButton}
            />
          )
        ) : (
          <>
            <div className="min-h-0 flex-1 overflow-auto">
              <ShopsTable
                shops={data?.items ?? null}
                isLoading={isLoading}
                sort={query.sort}
                onSort={handleSort}
                onEdit={setEditingShop}
                onDelete={setDeletingShop}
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

      {deletingShop && (
        <DeleteShopDialog
          shop={deletingShop}
          onConfirm={() => handleDelete(deletingShop)}
          onClose={() => setDeletingShop(null)}
        />
      )}
      {editingShop && (
        <ShopFormSheet
          shop={editingShop}
          onClose={() => setEditingShop(null)}
          onSaved={(shop) => {
            setEditingShop(null);
            showToast(`Đã cập nhật cửa hàng ${shop.name}.`);
            reload();
          }}
        />
      )}
      {isCreating && (
        <ShopFormSheet
          onClose={() => setIsCreating(false)}
          onSaved={(shop) => {
            setIsCreating(false);
            showToast(`Đã thêm cửa hàng ${shop.name}.`);
            reload();
          }}
        />
      )}
    </div>
  );
}
