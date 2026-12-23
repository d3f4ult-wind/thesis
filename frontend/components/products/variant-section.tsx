"use client";

import { Pencil, Plus, Trash2 } from "lucide-react";
import { DetailCard } from "@/components/products/detail-card";
import { ProductImage } from "@/components/products/product-image";
import { Button } from "@/components/ui/button";
import { cn, formatNumber } from "@/lib/utils";
import type { Product, ProductDetail } from "@/types/warehouse";

const HEAD_CLASS = "whitespace-nowrap px-3 py-2.5 font-medium";
const CELL_CLASS = "px-3 py-2.5";

interface VariantSectionProps {
  root: ProductDetail;
  onCreate: () => void;
  onEdit: (product: Product) => void;
  onDelete: (product: Product) => void;
}

export function VariantSection({ root, onCreate, onEdit, onDelete }: VariantSectionProps) {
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
          <table className="w-full text-left text-sm">
            <thead className="border-b border-zinc-200 bg-zinc-50 text-zinc-600">
              <tr className="divide-x divide-zinc-200">
                <th scope="col" className={cn(HEAD_CLASS, "w-15")}>Ảnh</th>
                <th scope="col" className={cn(HEAD_CLASS, "w-48")}>Thông tin</th>
                <th scope="col" className={cn(HEAD_CLASS, "w-28")}>Thuộc tính</th>
                <th scope="col" className={cn(HEAD_CLASS, "w-24")}>Đơn vị tính</th>
                <th scope="col" className={cn(HEAD_CLASS, "min-w-36 text-right")}>Giá bán</th>
                <th scope="col" className={cn(HEAD_CLASS, "min-w-36 text-right")}>Giá vốn</th>
                <th scope="col" className={cn(HEAD_CLASS, "w-24 text-right")}>Thao tác</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-zinc-200">
              {root.variants.map((variant) => {
                const unit = root.units.find((item) => item.id === variant.unit_id);
                const attributes = root.attributes.flatMap((attribute) =>
                  attribute.values
                    .filter((value) => variant.attribute_value_ids.includes(value.id))
                    .map((value) => ({ id: value.id, name: attribute.name, value: value.value })),
                );
                return (
                  <tr key={variant.id} className="divide-x divide-zinc-200 hover:bg-zinc-50">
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
                    <td className={cn(CELL_CLASS, "whitespace-nowrap text-right font-medium tabular-nums")}>
                      {formatNumber(variant.sale_price)} ₫
                    </td>
                    <td className={cn(CELL_CLASS, "whitespace-nowrap text-right tabular-nums text-zinc-600")}>
                      {formatNumber(variant.cost_price)} ₫
                    </td>
                    <td className={cn(CELL_CLASS, "whitespace-nowrap text-right")}>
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
