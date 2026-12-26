"use client";

import { useId } from "react";
import { Search } from "lucide-react";
import { useStockQuery } from "@/components/stock/use-stock-query";
import { Button } from "@/components/ui/button";
import { CONTROL_CLASS } from "@/components/ui/field";
import { Skeleton } from "@/components/ui/skeleton";
import { searchStock, STOCK_ENABLED } from "@/lib/stock";
import { useQuery } from "@/lib/use-query";
import { cn, formatNumber } from "@/lib/utils";
import type { StockItem } from "@/types/warehouse";

interface StockProductPickerProps {
  shopId: string;
  selected: StockItem | null;
  onSelect: (item: StockItem) => void;
}

export function StockProductPicker({ shopId, selected, onSelect }: StockProductPickerProps) {
  const name = useId();
  const query = useStockQuery();
  const { data, error, isLoading, reload } = useQuery(
    `stock-options:${shopId}:${JSON.stringify(query.paging)}`,
    (signal) => searchStock(shopId, { filters: [STOCK_ENABLED], ...query.paging }, signal),
  );

  return (
    <fieldset className="space-y-1.5">
      <legend className="text-sm font-medium">Sản phẩm</legend>
      <div className="overflow-hidden rounded-lg border border-zinc-200">
        <div className="relative border-b border-zinc-200 p-2">
          <Search
            className="pointer-events-none absolute left-5 top-1/2 size-4 -translate-y-1/2 text-zinc-400"
            strokeWidth={1.75}
            aria-hidden
          />
          <input
            type="search"
            aria-label="Tìm sản phẩm theo tên hoặc mã"
            placeholder="Tìm tên hoặc mã"
            value={query.text}
            onChange={(event) => query.setText(event.target.value)}
            onKeyDown={(event) => {
              if (event.key === "Enter") event.preventDefault();
            }}
            className={cn(CONTROL_CLASS, "w-full pl-9")}
          />
        </div>
        <div aria-busy={isLoading} className="h-56 overflow-y-auto">
          {error ? (
            <div role="alert" className="space-y-3 p-4 text-sm text-rose-700">
              <p>{error}</p>
              <Button variant="outline" onClick={reload}>
                Thử lại
              </Button>
            </div>
          ) : !data ? (
            <div role="status" aria-label="Đang tải sản phẩm" className="space-y-2 p-3">
              {Array.from({ length: 4 }, (_, index) => (
                <Skeleton key={index} className="h-9" />
              ))}
            </div>
          ) : data.items.length === 0 ? (
            <p className="p-4 text-sm text-zinc-600">
              {query.paging.keyword ? "Không có sản phẩm phù hợp." : "Chưa có sản phẩm nào bật tồn kho."}
            </p>
          ) : (
            <div className={cn(isLoading && "opacity-50")}>
              {data.items.map((item) => {
                const isSelected = selected?.product_id === item.product_id;
                return (
                  <label
                    key={item.product_id}
                    className={cn(
                      "flex cursor-pointer items-center gap-3 px-4 py-2 text-sm",
                      isSelected ? "bg-yellow-50" : "hover:bg-zinc-50",
                    )}
                  >
                    <input
                      type="radio"
                      name={name}
                      checked={isSelected}
                      onChange={() => onSelect(item)}
                      className="size-4 shrink-0 accent-yellow-500 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-yellow-500"
                    />
                    <span className="min-w-0 flex-1">
                      <span className="block break-words font-medium">{item.product_name}</span>
                      <span className="font-mono text-xs tabular-nums text-zinc-600">{item.product_code}</span>
                    </span>
                    <span className="shrink-0 tabular-nums text-zinc-600">Tồn {formatNumber(item.stock)}</span>
                  </label>
                );
              })}
              {data.total_items > data.items.length && (
                <p className="border-t border-zinc-200 px-4 py-2.5 text-sm text-zinc-600">
                  Còn {data.total_items - data.items.length} sản phẩm khác, nhập tên hoặc mã để tìm.
                </p>
              )}
            </div>
          )}
        </div>
      </div>
    </fieldset>
  );
}
