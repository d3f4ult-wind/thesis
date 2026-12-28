"use client";

/**
 * BẢNG SẢN PHẨM. Chủ thấy cột giá nhập (đang che, bấm mới hiện), ô chọn nhiều và các nút sửa, ngừng kinh doanh.
 * Nhân viên chỉ thấy tên, mã, danh mục, tồn và giá bán.
 */
import { useState } from "react";
import Link from "next/link";
import {
  ArrowDown,
  ArrowUp,
  ChevronDown,
  ChevronRight,
  ChevronsUpDown,
  CirclePlay,
  CircleStop,
  CornerDownRight,
  SquarePen,
} from "lucide-react";
import { CostPrice, RevealAllButton } from "@/components/products/cost-price";
import { ProductPhoto } from "@/components/products/product-photo";
import { useCostReveal } from "@/components/products/use-cost-reveal";
import type { ProductSelection } from "@/components/products/use-product-selection";
import type { ProductRow } from "@/components/products/use-products";
import { StockButton } from "@/components/stock/stock-button";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { Skeleton } from "@/components/ui/skeleton";
import { TABLE_CLASS } from "@/components/ui/table";
import { cn, formatMoney } from "@/lib/utils";
import type { SortItem } from "@/types/paging";
import type { Product, ProductCategory, ProductField } from "@/types/warehouse";

interface ProductColumn {
  field: ProductField;
  label: string;
  isSortable: boolean;
  isNumeric?: boolean;
  isManagerOnly?: boolean;
  className?: string;
}

const COLUMNS: ProductColumn[] = [
  { field: "name", label: "Sản phẩm", isSortable: true },
  { field: "code", label: "Mã", isSortable: true, className: "hidden md:table-cell" },
  { field: "product_category_id", label: "Danh mục", isSortable: false, className: "hidden 2xl:table-cell" },
  { field: "has_stock", label: "Tồn kho", isSortable: false, isNumeric: true },
  { field: "sale_price", label: "Giá bán", isSortable: true, isNumeric: true, className: "hidden sm:table-cell" },
  {
    field: "cost_price",
    label: "Giá nhập",
    isSortable: true,
    isNumeric: true,
    isManagerOnly: true,
    className: "hidden lg:table-cell",
  },
];

const HEAD_CLASS = "sticky top-0 z-10 border-b border-zinc-200 bg-zinc-50 px-3 py-2.5 font-medium text-zinc-600";
const CELL_CLASS = "border-b border-zinc-200 px-3 py-2.5";

interface ProductsTableProps {
  shopId: string;
  rows: ProductRow[] | null;
  categories: ProductCategory[];
  isLoading: boolean;
  isSearching: boolean;
  isManager: boolean;
  selection: ProductSelection;
  sort: SortItem<ProductField>;
  onSort: (field: ProductField) => void;
  onStockChanged: () => void;
  onActiveChange: (product: Product) => void;
}

export function ProductsTable({
  shopId,
  rows,
  categories,
  isLoading,
  isSearching,
  isManager,
  selection,
  sort,
  onSort,
  onStockChanged,
  onActiveChange,
}: ProductsTableProps) {
  const [toggledIds, setToggledIds] = useState<string[]>([]);
  const reveal = useCostReveal();
  const columns = COLUMNS.filter((column) => isManager || !column.isManagerOnly);

  function isExpanded(id: string) {
    return isSearching !== toggledIds.includes(id);
  }

  function handleToggle(id: string) {
    setToggledIds((current) => (current.includes(id) ? current.filter((item) => item !== id) : [...current, id]));
  }

  function renderProduct(product: Product, variants: Product[], isNested: boolean) {
    const variantCount = variants.length;
    const isSelected = selection.isSelected(product);
    const category = categories.find((item) => item.id === product.product_category_id);
    const isVariant = product.parent_id !== null;
    const isOpen = isExpanded(product.id);
    const ToggleIcon = isOpen ? ChevronDown : ChevronRight;
    return (
      <tr
        key={product.id}
        className={cn(
          "hover:bg-yellow-50",
          isSelected ? "bg-yellow-50" : isNested && "bg-zinc-50/70",
          !product.is_active && "text-zinc-500",
        )}
      >
        {isManager && (
          <td className={cn(CELL_CLASS, "w-10")}>
            <Checkbox
              label={variantCount > 0 ? `Chọn ${product.name} và ${variantCount} biến thể` : `Chọn ${product.name}`}
              checked={isSelected}
              disabled={isLoading}
              onChange={() => selection.toggle(product)}
            />
          </td>
        )}
        <td className={cn(CELL_CLASS, "min-w-52")}>
          <div className={cn("flex items-center gap-2", isNested && "pl-16")}>
            {isNested ? (
              <CornerDownRight className="size-4 shrink-0 text-zinc-400" strokeWidth={1.75} aria-hidden />
            ) : variantCount > 0 ? (
              <Button
                variant="ghost"
                size="icon"
                className="size-8"
                aria-expanded={isOpen}
                aria-label={`${isOpen ? "Thu gọn" : "Mở rộng"} biến thể của ${product.name}`}
                onClick={() => handleToggle(product.id)}
              >
                <ToggleIcon className="size-4" strokeWidth={1.75} aria-hidden />
              </Button>
            ) : (
              <span className="w-8 shrink-0" />
            )}
            <ProductPhoto name={product.name} imageUrl={product.image_url} className="size-9" />
            <div className="min-w-0">
              {isVariant || !isManager ? (
                <span className="break-words font-medium">{product.name}</span>
              ) : (
                <Link
                  href={`/shops/${shopId}/products/${product.id}`}
                  className="break-words rounded font-medium hover:text-amber-700 hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
                >
                  {product.name}
                </Link>
              )}{" "}
              {variantCount > 0 && <Badge tone="neutral">{variantCount} biến thể</Badge>}
              {!isNested && isVariant && <Badge tone="info">Biến thể</Badge>}{" "}
              {!product.is_active && <Badge tone="neutral">Đã ngừng</Badge>}
              <div className="font-mono text-xs tabular-nums text-zinc-600 md:hidden">{product.code}</div>
              <div className="tabular-nums sm:hidden">
                {formatMoney(product.sale_price)}/{product.unit_name}
              </div>
            </div>
          </div>
        </td>
        <td className={cn(CELL_CLASS, "hidden whitespace-nowrap font-mono text-xs tabular-nums md:table-cell")}>
          {product.code}
        </td>
        <td className={cn(CELL_CLASS, "hidden text-zinc-600 2xl:table-cell")}>{category?.name ?? "—"}</td>
        <td className={cn(CELL_CLASS, "whitespace-nowrap text-right tabular-nums")}>
          <StockButton shopId={shopId} product={product} onChanged={onStockChanged} />
          {product.has_stock && <div className="text-xs text-zinc-600">{product.unit_name}</div>}
        </td>
        <td className={cn(CELL_CLASS, "hidden whitespace-nowrap text-right font-medium tabular-nums sm:table-cell")}>
          {formatMoney(product.sale_price)}
        </td>
        {isManager && (
          <td
            className={cn(CELL_CLASS, "hidden whitespace-nowrap text-right tabular-nums text-zinc-600 lg:table-cell")}
          >
            <CostPrice product={product} reveal={reveal} />
          </td>
        )}
        {isManager && (
          <td className={cn(CELL_CLASS, "whitespace-nowrap text-right")}>
            {!isNested && (
              <Link
                href={`/shops/${shopId}/products/${product.parent_id ?? product.id}`}
                title={isVariant ? "Chi tiết sản phẩm gốc" : "Chi tiết"}
                aria-label={isVariant ? `Chi tiết sản phẩm gốc của ${product.name}` : `Chi tiết ${product.name}`}
                className="inline-flex size-9 items-center justify-center rounded-lg align-middle text-zinc-600 hover:bg-zinc-100 hover:text-zinc-900 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
              >
                <SquarePen className="size-4" strokeWidth={1.75} aria-hidden />
              </Link>
            )}
            <Button
              variant="ghost"
              size="icon"
              title={product.is_active ? "Ngừng kinh doanh" : "Kinh doanh lại"}
              aria-label={`${product.is_active ? "Ngừng kinh doanh" : "Kinh doanh lại"} ${product.name}`}
              className="align-middle"
              onClick={() => onActiveChange(product)}
            >
              {product.is_active ? (
                <CircleStop className="size-4" strokeWidth={1.75} aria-hidden />
              ) : (
                <CirclePlay className="size-4" strokeWidth={1.75} aria-hidden />
              )}
            </Button>
          </td>
        )}
      </tr>
    );
  }

  return (
    <table aria-busy={isLoading} className={TABLE_CLASS}>
      <thead>
        <tr>
          {isManager && (
            <th scope="col" className={cn(HEAD_CLASS, "w-10")}>
              <Checkbox
                label="Chọn tất cả sản phẩm trên trang"
                checked={selection.isAllSelected}
                disabled={isLoading || !rows}
                onChange={selection.toggleAll}
              />
            </th>
          )}
          {columns.map(({ field, label, isSortable, isNumeric, className }) => {
            const isSorted = sort.name === field;
            const Icon = !isSorted ? ChevronsUpDown : sort.direction === "ASC" ? ArrowUp : ArrowDown;
            return (
              <th
                key={field}
                scope="col"
                aria-sort={isSorted ? (sort.direction === "ASC" ? "ascending" : "descending") : undefined}
                className={cn(HEAD_CLASS, isNumeric && "text-right", className)}
              >
                {isSortable ? (
                  <button
                    type="button"
                    onClick={() => onSort(field)}
                    className="inline-flex items-center gap-1 whitespace-nowrap rounded hover:text-zinc-900 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
                  >
                    {label}
                    <Icon className={cn("size-3.5", isSorted && "text-amber-700")} strokeWidth={1.75} aria-hidden />
                  </button>
                ) : (
                  label
                )}
                {field === "cost_price" && (
                  <span className="ml-1">
                    <RevealAllButton reveal={reveal} />
                  </span>
                )}
              </th>
            );
          })}
          {isManager && (
            <th scope="col" className={cn(HEAD_CLASS, "text-right")}>
              Thao tác
            </th>
          )}
        </tr>
      </thead>
      <tbody className={cn(rows && isLoading && "opacity-50")}>
        {rows === null
          ? Array.from({ length: 8 }, (_, index) => (
              <tr key={index}>
                {isManager && (
                  <td className={cn(CELL_CLASS, "w-10")}>
                    <Skeleton className="size-4" />
                  </td>
                )}
                {columns.map(({ field, className }) => (
                  <td key={field} className={cn(CELL_CLASS, className)}>
                    <Skeleton className="my-2 h-5 w-24" />
                  </td>
                ))}
                {isManager && (
                  <td className={CELL_CLASS}>
                    <Skeleton className="ml-auto h-5 w-16" />
                  </td>
                )}
              </tr>
            ))
          : rows.flatMap(({ product, variants }) => [
              renderProduct(product, variants, false),
              ...(isExpanded(product.id) ? variants.map((variant) => renderProduct(variant, [], true)) : []),
            ])}
      </tbody>
    </table>
  );
}
