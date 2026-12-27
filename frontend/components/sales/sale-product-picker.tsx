"use client";

import { useState } from "react";
import { Plus, Search } from "lucide-react";
import { UNCATEGORIZED } from "@/components/products/use-products";
import { CategoryFilter } from "@/components/sales/category-filter";
import { ProductSummary } from "@/components/sales/product-summary";
import { useStockQuery } from "@/components/stock/use-stock-query";
import { Button } from "@/components/ui/button";
import { CONTROL_CLASS } from "@/components/ui/field";
import { Skeleton } from "@/components/ui/skeleton";
import { searchProducts } from "@/lib/products";
import { useQuery } from "@/lib/use-query";
import { cn } from "@/lib/utils";
import type { FilterItem } from "@/types/paging";
import type { Product, ProductField } from "@/types/warehouse";

function toFilters(categoryId: string): FilterItem<ProductField>[] {
  if (!categoryId) return [];
  if (categoryId === UNCATEGORIZED) return [{ name: "product_category_id", type: "NULL" }];
  return [{ name: "product_category_id", type: "EQUAL", value: categoryId }];
}

interface SaleProductPickerProps {
  shopId: string;
  version?: number;
  className?: string;
  onSelect: (product: Product) => void;
}

export function SaleProductPicker({
  shopId,
  version = 0,
  className,
  onSelect,
}: SaleProductPickerProps) {
  const query = useStockQuery();
  const [categoryId, setCategoryId] = useState("");
  const { data, error, isLoading, reload } = useQuery(
    `sale-products:${version}:${shopId}:${categoryId}:${JSON.stringify(query.paging)}`,
    (signal) => searchProducts(shopId, { filters: toFilters(categoryId), ...query.paging }, signal),
  );
  const pageCount = data ? Math.ceil(data.total_items / query.paging.page_size) : 1;

  return (
    <section
      aria-label="Tìm sản phẩm"
      className="flex min-w-0 flex-col overflow-hidden rounded-xl border border-zinc-200 bg-white shadow-xs"
    >
      <div className="relative shrink-0 border-b border-zinc-200 p-3">
        <Search
          className="pointer-events-none absolute left-6 top-1/2 size-4 -translate-y-1/2 text-zinc-400"
          strokeWidth={1.75}
          aria-hidden
        />
        <input
          type="search"
          aria-label="Tìm sản phẩm theo tên hoặc mã"
          placeholder="Tìm tên hoặc mã sản phẩm"
          value={query.text}
          onChange={(event) => query.setText(event.target.value)}
          onKeyDown={(event) => {
            if (event.key === "Enter") event.preventDefault();
          }}
          className={cn(CONTROL_CLASS, "w-full pl-9")}
        />
      </div>
      <CategoryFilter
        shopId={shopId}
        selectedId={categoryId}
        onSelect={(id) => {
          setCategoryId(id);
          query.setPageIndex(1);
        }}
      />
      <div aria-busy={isLoading} className={cn("overflow-y-auto", className)}>
        {error ? (
          <div role="alert" className="space-y-3 p-4 text-sm text-rose-700">
            <p>{error}</p>
            <Button variant="outline" onClick={reload}>
              Thử lại
            </Button>
          </div>
        ) : !data ? (
          <div role="status" aria-label="Đang tải sản phẩm" className="space-y-2 p-3">
            {Array.from({ length: 6 }, (_, index) => (
              <Skeleton key={index} className="h-12" />
            ))}
          </div>
        ) : data.items.length === 0 ? (
          <p className="p-4 text-sm text-zinc-600">
            {query.paging.keyword || categoryId ? "Không có sản phẩm phù hợp." : "Cửa hàng chưa có sản phẩm nào."}
          </p>
        ) : (
          <ul className={cn("divide-y divide-zinc-200", isLoading && "opacity-50")}>
            {data.items.map((product) => (
              <li key={product.id}>
                <button
                  type="button"
                  aria-label={`Thêm ${product.name} vào đơn`}
                  onClick={() => onSelect(product)}
                  className="flex w-full items-center gap-3 px-3 py-2.5 text-left text-sm hover:bg-yellow-50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-yellow-500"
                >
                  <ProductSummary product={product} />
                  <Plus className="size-4 shrink-0 text-amber-700" strokeWidth={1.75} aria-hidden />
                </button>
              </li>
            ))}
          </ul>
        )}
      </div>
      {data && pageCount > 1 && (
        <div className="flex shrink-0 items-center justify-between gap-2 border-t border-zinc-200 p-3 text-sm tabular-nums text-zinc-600">
          <Button
            variant="outline"
            disabled={query.paging.page_index <= 1}
            onClick={() => query.setPageIndex(query.paging.page_index - 1)}
          >
            Trước
          </Button>
          {query.paging.page_index} / {pageCount}
          <Button
            variant="outline"
            disabled={query.paging.page_index >= pageCount}
            onClick={() => query.setPageIndex(query.paging.page_index + 1)}
          >
            Sau
          </Button>
        </div>
      )}
    </section>
  );
}
