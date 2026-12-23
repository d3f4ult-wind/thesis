"use client";

import { Pencil, Plus, Trash2 } from "lucide-react";
import { DetailCard } from "@/components/products/detail-card";
import { selectedValueNames } from "@/components/products/product-form";
import { ProductImage } from "@/components/products/product-image";
import { Button } from "@/components/ui/button";
import { formatNumber } from "@/lib/utils";
import type { Product, ProductDetail } from "@/types/warehouse";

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
        <ul className="divide-y divide-zinc-200">
          {root.variants.map((variant) => {
            const unit = root.units.find((item) => item.id === variant.unit_id);
            const details = [...selectedValueNames(root.attributes, variant.attribute_value_ids), unit?.name];
            return (
              <li key={variant.id} className="flex items-center gap-3 px-4 py-2.5 text-sm">
                <ProductImage imageUrl={variant.image_url} className="size-9" />
                <div className="min-w-0 flex-1">
                  <p className="break-words font-medium">{variant.name}</p>
                  <p className="break-words text-zinc-600">
                    <span className="font-mono text-xs tabular-nums">{variant.code || "Mã tự sinh"}</span>
                    {details.filter(Boolean).map((detail, index) => (
                      <span key={index}> · {detail}</span>
                    ))}
                  </p>
                </div>
                <span className="whitespace-nowrap font-medium tabular-nums">{formatNumber(variant.sale_price)} ₫</span>
                <span className="flex shrink-0">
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
                </span>
              </li>
            );
          })}
        </ul>
      )}
    </DetailCard>
  );
}
