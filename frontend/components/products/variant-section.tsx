"use client";

import { Pencil, Plus, Trash2 } from "lucide-react";
import { DetailCard } from "@/components/products/detail-card";
import { ProductImage } from "@/components/products/product-image";
import { StockButton } from "@/components/stock/stock-button";
import { Button } from "@/components/ui/button";
import { TABLE_CLASS } from "@/components/ui/table";
import { cn, formatNumber } from "@/lib/utils";
import type { Product, ProductDetail } from "@/types/warehouse";

const HEAD_CLASS = "whitespace-nowrap border-b border-zinc-200 bg-zinc-50 px-3 py-2.5 font-medium text-zinc-600";
const CELL_CLASS = "border-b border-zinc-200 px-3 py-2.5";
const PINNED_CLASS = "sticky right-0 shadow-[-1px_0_0_var(--color-zinc-200)]";

interface VariantSectionProps {
  root: ProductDetail;
  onStockChanged?: () => void;
  onCreate: () => void;
  onEdit: (product: Product) => void;
  onDelete: (product: Product) => void;
}

export function VariantSection({ root, onStockChanged, onCreate, onEdit, onDelete }: VariantSectionProps) {
  return (
    <DetailCard
      title={root.variants.length > 0 ? `Biến thể (${root.variants.length})` : "Biến thể"}
      action={
        <Button variant="outline" className="h-9 px-3" onClick={onCreate}>
          <Plus className="size-4" strokeWidth={1.75} aria-hidden />
          Thêm biến thể
        </Button>
      }
    >
      {root.variants.length === 0 ? (
        <p className="px-4 py-6 text-sm text-zinc-600">
          Chưa có biến thể. Thêm thuộc tính trước để chọn được giá trị cho từng biến thể.
        </p>
      ) : (
        <div className="overflow-x-auto">
          <table className={TABLE_CLASS}>
            <thead>
              <tr>
                <th scope="col" className={cn(HEAD_CLASS, "w-15")}>Ảnh</th>
                <th scope="col" className={cn(HEAD_CLASS, "w-48")}>Thông tin</th>
                <th scope="col" className={cn(HEAD_CLASS, "w-28")}>Thuộc tính</th>
                <th scope="col" className={cn(HEAD_CLASS, "w-24")}>Đơn vị tính</th>
                <th scope="col" className={cn(HEAD_CLASS, "w-24 text-right")}>Tồn kho</th>
                <th scope="col" className={cn(HEAD_CLASS, "min-w-36 text-right")}>Giá bán</th>
                <th scope="col" className={cn(HEAD_CLASS, "min-w-36 text-right")}>Giá vốn</th>
                <th scope="col" className={cn(HEAD_CLASS, PINNED_CLASS, "w-24 text-right")}>Thao tác</th>
              </tr>
            </thead>
            <tbody className="[&>tr:last-child>td]:border-b-0">
              {root.variants.map((variant) => {
                const unit = root.units.find((item) => item.id === variant.unit_id);
                const attributes = root.attributes.flatMap((attribute) =>
                  attribute.values
                    .filter((value) => variant.attribute_value_ids.includes(value.id))
                    .map((value) => ({ id: value.id, name: attribute.name, value: value.value })),
                );
                return (
                  <tr key={variant.id} className="group hover:bg-zinc-50">
                    <td className={CELL_CLASS}>
                      <ProductImage imageUrl={variant.image_url} className="size-9" />
                    </td>
                    <td className={cn(CELL_CLASS, "min-w-40")}>
                      <p className="break-words font-medium">{variant.name}</p>
                      <p className="font-mono text-xs tabular-nums text-zinc-600">{variant.code || "Mã tự sinh"}</p>
                    </td>
                    <td className={cn(CELL_CLASS, "min-w-24")}>
                      {attributes.length === 0
                        ? "—"
                        : attributes.map(({ id, name, value }) => (
                            <p key={id} className="break-words">
                              <span className="text-zinc-600">{name}:</span> {value}
                            </p>
                          ))}
                    </td>
                    <td className={cn(CELL_CLASS, "break-words")}>{unit?.name ?? "—"}</td>
                    <td className={cn(CELL_CLASS, "whitespace-nowrap text-right tabular-nums")}>
                      {onStockChanged ? (
                        <StockButton shopId={variant.shop_id} product={variant} onChanged={onStockChanged} />
                      ) : variant.has_stock ? (
                        formatNumber(variant.stock)
                      ) : (
                        "—"
                      )}
                    </td>
                    <td className={cn(CELL_CLASS, "whitespace-nowrap text-right font-medium tabular-nums")}>
                      {formatNumber(variant.sale_price)} ₫
                    </td>
                    <td className={cn(CELL_CLASS, "whitespace-nowrap text-right tabular-nums text-zinc-600")}>
                      {formatNumber(variant.cost_price)} ₫
                    </td>
                    <td className={cn(CELL_CLASS, PINNED_CLASS, "whitespace-nowrap bg-white text-right group-hover:bg-zinc-50")}>
                      <Button
                        variant="ghost"
                        size="icon"
                        title="Sửa"
                        aria-label={`Sửa biến thể ${variant.name}`}
                        onClick={() => onEdit(variant)}
                      >
                        <Pencil className="size-4" strokeWidth={1.75} aria-hidden />
                      </Button>
                      <Button
                        variant="ghost"
                        size="icon"
                        title="Xóa"
                        aria-label={`Xóa biến thể ${variant.name}`}
                        className="hover:bg-rose-50 hover:text-rose-700"
                        onClick={() => onDelete(variant)}
                      >
                        <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
                      </Button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </DetailCard>
  );
}
