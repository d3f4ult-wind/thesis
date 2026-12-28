"use client";

/** Ô gõ để thêm món vào phiếu nhập: gõ tên hoặc mã, dùng phím mũi tên và Enter để chọn, không cần chuột. */
import { useId, useState } from "react";
import { Plus } from "lucide-react";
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

interface AddProductComboboxProps {
  shopId: string;
  /** Chỉ cho chọn những món thỏa điều kiện này, ví dụ đang kinh doanh. */
  filters?: FilterItem<ProductField>[];
  onSelect: (product: Product) => void;
}

export function AddProductCombobox({ shopId, filters = [], onSelect }: AddProductComboboxProps) {
  const listId = useId();
  const query = useStockQuery();
  const [isOpen, setIsOpen] = useState(false);
  const [activeIndex, setActiveIndex] = useState(0);
  const { keyword } = query.paging;
  const { data, error, isLoading, reload } = useQuery(
    `add-product:${shopId}:${JSON.stringify(query.paging)}`,
    async (signal) => (keyword ? searchProducts(shopId, { filters, ...query.paging }, signal) : null),
  );
  const text = query.text.trim();
  const isExpanded = isOpen && text !== "";
  const isPending = isLoading || text !== (keyword ?? "");
  const products = isPending || !data ? [] : data.items;

  function handleSelect(product: Product) {
    onSelect(product);
    query.setText("");
    setIsOpen(false);
  }

  function handleKeyDown(event: React.KeyboardEvent) {
    if (event.nativeEvent.isComposing) return;
    if (event.key === "Enter") {
      event.preventDefault();
      if (isExpanded && products[activeIndex]) handleSelect(products[activeIndex]);
    } else if (event.key === "Escape" && isExpanded) {
      event.preventDefault();
      event.stopPropagation();
      setIsOpen(false);
    } else if ((event.key === "ArrowDown" || event.key === "ArrowUp") && text) {
      event.preventDefault();
      setIsOpen(true);
      if (!isExpanded || products.length === 0) return;
      const step = event.key === "ArrowDown" ? 1 : -1;
      setActiveIndex((activeIndex + step + products.length) % products.length);
    }
  }

  return (
    <div
      className="relative"
      onBlur={(event) => {
        if (!event.currentTarget.contains(event.relatedTarget)) setIsOpen(false);
      }}
    >
      <Plus
        className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-amber-700"
        strokeWidth={1.75}
        aria-hidden
      />
      <input
        type="text"
        role="combobox"
        autoComplete="off"
        aria-label="Thêm sản phẩm"
        aria-autocomplete="list"
        aria-expanded={isExpanded}
        aria-controls={isExpanded ? listId : undefined}
        aria-activedescendant={isExpanded && products[activeIndex] ? `${listId}-${activeIndex}` : undefined}
        placeholder="Thêm sản phẩm"
        value={query.text}
        onFocus={() => setIsOpen(true)}
        onChange={(event) => {
          query.setText(event.target.value);
          setActiveIndex(0);
          setIsOpen(true);
        }}
        onKeyDown={handleKeyDown}
        className={cn(CONTROL_CLASS, "w-full pl-9")}
      />
      {isExpanded && (
        <div className="absolute inset-x-0 top-full z-20 mt-1 max-h-60 overflow-y-auto rounded-lg border border-zinc-200 bg-white shadow-md">
          {isPending ? (
            <div role="status" aria-label="Đang tìm sản phẩm" className="space-y-2 p-3">
              {Array.from({ length: 3 }, (_, index) => (
                <Skeleton key={index} className="h-10" />
              ))}
            </div>
          ) : error ? (
            <div role="alert" className="space-y-3 p-3 text-sm text-rose-700">
              <p>{error}</p>
              <Button variant="outline" onClick={reload}>
                Thử lại
              </Button>
            </div>
          ) : products.length === 0 ? (
            <p role="status" className="p-3 text-sm text-zinc-600">
              Không có sản phẩm phù hợp.
            </p>
          ) : (
            <>
              <ul id={listId} role="listbox" aria-label="Sản phẩm" className="divide-y divide-zinc-200">
                {products.map((product, index) => (
                  <li
                    key={product.id}
                    id={`${listId}-${index}`}
                    ref={index === activeIndex ? (element) => element?.scrollIntoView({ block: "nearest" }) : undefined}
                    role="option"
                    aria-selected={index === activeIndex}
                    onMouseDown={(event) => event.preventDefault()}
                    onClick={() => handleSelect(product)}
                    className={cn(
                      "flex cursor-pointer items-center gap-3 px-3 py-2 text-sm",
                      index === activeIndex ? "bg-yellow-50" : "hover:bg-zinc-50",
                    )}
                  >
                    <ProductSummary product={product} />
                  </li>
                ))}
              </ul>
              {data && data.total_items > products.length && (
                <p className="border-t border-zinc-200 px-3 py-2 text-sm text-zinc-600">
                  Còn {data.total_items - products.length} sản phẩm khác, gõ thêm để thu hẹp.
                </p>
              )}
            </>
          )}
        </div>
      )}
    </div>
  );
}
