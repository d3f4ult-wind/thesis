"use client";

/** Cột danh mục bên trái trang sản phẩm. Nhân viên chỉ bấm để lọc, chủ thêm sửa xóa được. */
import { Pencil, Plus, Trash2 } from "lucide-react";
import { UNCATEGORIZED } from "@/components/products/use-products";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import type { ProductCategory } from "@/types/warehouse";

interface CategoryPanelProps {
  categories: ProductCategory[] | null;
  error: string;
  selectedId: string;
  isReadOnly: boolean;
  onSelect: (categoryId: string) => void;
  onCreate: () => void;
  onEdit: (category: ProductCategory) => void;
  onDelete: (category: ProductCategory) => void;
  onReload: () => void;
}

export function CategoryPanel({
  categories,
  error,
  selectedId,
  isReadOnly,
  onSelect,
  onCreate,
  onEdit,
  onDelete,
  onReload,
}: CategoryPanelProps) {
  function renderOption(id: string, name: string, actions?: React.ReactNode) {
    const isSelected = selectedId === id;
    return (
      <li key={id} className={cn("flex items-center rounded-lg", isSelected ? "bg-yellow-100/70" : "hover:bg-zinc-100")}>
        <button
          type="button"
          aria-pressed={isSelected}
          onClick={() => onSelect(id)}
          className={cn(
            "min-w-0 flex-1 truncate rounded-lg px-3 py-2 text-left text-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500",
            isSelected ? "font-medium text-yellow-800" : "text-zinc-600",
          )}
          title={name}
        >
          {name}
        </button>
        {actions}
      </li>
    );
  }

  function renderActions(category: ProductCategory) {
    return (
      <span className="flex shrink-0">
        <Button
          variant="ghost"
          size="icon"
          className="size-8"
          title="Sửa"
          aria-label={`Sửa danh mục ${category.name}`}
          onClick={() => onEdit(category)}
        >
          <Pencil className="size-3.5" strokeWidth={1.75} aria-hidden />
        </Button>
        <Button
          variant="ghost"
          size="icon"
          className="size-8 hover:bg-rose-50 hover:text-rose-700"
          title="Xóa"
          aria-label={`Xóa danh mục ${category.name}`}
          onClick={() => onDelete(category)}
        >
          <Trash2 className="size-3.5" strokeWidth={1.75} aria-hidden />
        </Button>
      </span>
    );
  }

  return (
    <div className="flex min-h-0 flex-1 flex-col">
      <div className="min-h-0 flex-1 overflow-y-auto p-2">
        {error ? (
          <div className="space-y-3 p-3 text-sm text-rose-700">
            <p>{error}</p>
            <Button variant="outline" onClick={onReload}>
              Thử lại
            </Button>
          </div>
        ) : !categories ? (
          <div role="status" aria-label="Đang tải danh mục" className="space-y-2 p-1">
            {Array.from({ length: 5 }, (_, index) => (
              <Skeleton key={index} className="h-8" />
            ))}
          </div>
        ) : (
          <ul className="space-y-0.5">
            {renderOption("", "Tất cả sản phẩm")}
            {categories.map((category) =>
              renderOption(category.id, category.name, isReadOnly ? null : renderActions(category)),
            )}
            {renderOption(UNCATEGORIZED, "Chưa phân loại")}
          </ul>
        )}
      </div>
      {!isReadOnly && (
        <div className="border-t border-zinc-200 p-2">
          <Button variant="ghost" className="w-full" onClick={onCreate}>
            <Plus className="size-4" strokeWidth={1.75} aria-hidden />
            Thêm danh mục
          </Button>
        </div>
      )}
    </div>
  );
}
