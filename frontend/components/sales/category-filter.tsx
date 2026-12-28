"use client";

/** Hàng nút lọc nhanh theo danh mục ở màn hình bán hàng. */
import { UNCATEGORIZED } from "@/components/products/use-products";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { getCategories } from "@/lib/products";
import { useQuery } from "@/lib/use-query";
import { cn } from "@/lib/utils";

interface CategoryFilterProps {
  shopId: string;
  selectedId: string;
  onSelect: (categoryId: string) => void;
}

export function CategoryFilter({ shopId, selectedId, onSelect }: CategoryFilterProps) {
  const { data, error, reload } = useQuery(`categories:${shopId}`, (signal) => getCategories(shopId, signal));

  if (error) {
    return (
      <div role="alert" className="flex items-center justify-between gap-3 border-b border-zinc-200 p-3 text-sm text-rose-700">
        <p>{error}</p>
        <Button variant="outline" onClick={reload}>
          Thử lại
        </Button>
      </div>
    );
  }
  if (!data) {
    return (
      <div role="status" aria-label="Đang tải danh mục" className="flex gap-2 border-b border-zinc-200 p-3">
        {Array.from({ length: 4 }, (_, index) => (
          <Skeleton key={index} className="h-8 w-20" />
        ))}
      </div>
    );
  }
  if (data.length === 0) return null;

  const options = [{ id: "", name: "Tất cả" }, ...data, { id: UNCATEGORIZED, name: "Chưa phân loại" }];
  return (
    <div
      role="group"
      aria-label="Lọc theo danh mục"
      className="flex max-h-36 shrink-0 flex-wrap gap-2 overflow-y-auto border-b border-zinc-200 p-3"
    >
      {options.map(({ id, name }) => {
        const isSelected = selectedId === id;
        return (
          <button
            key={id}
            type="button"
            aria-pressed={isSelected}
            title={name}
            onClick={() => onSelect(id)}
            className={cn(
              "h-8 max-w-48 truncate rounded-lg border px-3 text-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500",
              isSelected
                ? "border-yellow-500 bg-yellow-100/70 font-medium text-yellow-800"
                : "border-zinc-200 text-zinc-600 hover:border-zinc-300 hover:bg-zinc-50",
            )}
          >
            {name}
          </button>
        );
      })}
    </div>
  );
}
