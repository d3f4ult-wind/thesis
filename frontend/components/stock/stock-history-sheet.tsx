"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Overlay } from "@/components/ui/overlay";
import { Pagination } from "@/components/ui/pagination";
import { Skeleton } from "@/components/ui/skeleton";
import { searchStockSlips } from "@/lib/stock";
import { useQuery } from "@/lib/use-query";
import { cn, formatDateTime, formatNumber } from "@/lib/utils";
import type { StockItem } from "@/types/warehouse";

interface StockHistorySheetProps {
  shopId: string;
  item: StockItem;
  onClose: () => void;
}

export function StockHistorySheet({ shopId, item, onClose }: StockHistorySheetProps) {
  const [paging, setPaging] = useState({ page_index: 1, page_size: 20 });
  const { data, error, isLoading, reload } = useQuery(
    `stock-history:${item.product_id}:${JSON.stringify(paging)}`,
    (signal) =>
      searchStockSlips(
        shopId,
        { filters: [{ name: "product_id", type: "EQUAL", value: item.product_id }], ...paging },
        signal,
      ),
  );

  return (
    <Overlay title="Lịch sử kho" placement="right" onClose={onClose}>
      <div className="shrink-0 border-b border-zinc-200 px-5 py-3 text-sm">
        <p className="break-words font-medium">{item.product_name}</p>
        <p className="tabular-nums text-zinc-600">
          Tồn hiện tại: {formatNumber(item.stock)} {item.unit_name}
        </p>
      </div>
      <div aria-busy={isLoading} className="min-h-0 flex-1 overflow-y-auto">
        {error ? (
          <div role="alert" className="space-y-3 p-5 text-sm text-rose-700">
            <p>{error}</p>
            <Button variant="outline" onClick={reload}>
              Thử lại
            </Button>
          </div>
        ) : !data ? (
          <div role="status" aria-label="Đang tải lịch sử kho" className="space-y-3 p-5">
            {Array.from({ length: 6 }, (_, index) => (
              <Skeleton key={index} className="h-10" />
            ))}
          </div>
        ) : data.items.length === 0 ? (
          <p className="p-5 text-sm text-zinc-600">Sản phẩm chưa có phiếu nhập hoặc xuất kho.</p>
        ) : (
          <ul className={cn("divide-y divide-zinc-200 text-sm", isLoading && "opacity-50")}>
            {data.items.map((slip) => (
              <li key={slip.id} className="flex items-start justify-between gap-3 px-5 py-2.5">
                <div className="min-w-0">
                  <p className="font-medium">{slip.amount > 0 ? "Nhập kho" : "Xuất kho"}</p>
                  <p className="tabular-nums text-zinc-600">
                    {formatDateTime(slip.created_at)} · {slip.account_name} ({slip.account_phone})
                  </p>
                  {slip.note && <p className="break-words text-zinc-600">{slip.note}</p>}
                </div>
                <span
                  className={cn(
                    "shrink-0 font-medium tabular-nums",
                    slip.amount > 0 ? "text-emerald-700" : "text-rose-700",
                  )}
                >
                  {slip.amount > 0 && "+"}
                  {formatNumber(slip.amount)}
                </span>
              </li>
            ))}
          </ul>
        )}
      </div>
      {data && data.total_items > 0 && (
        <Pagination
          pageIndex={paging.page_index}
          pageSize={paging.page_size}
          totalItems={data.total_items}
          onPageChange={(pageIndex) => setPaging((current) => ({ ...current, page_index: pageIndex }))}
          onPageSizeChange={(pageSize) => setPaging({ page_index: 1, page_size: pageSize })}
        />
      )}
    </Overlay>
  );
}
