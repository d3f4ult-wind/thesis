"use client";

/** Bảng biến thể của một sản phẩm. Đang thêm mới thì bỏ được khỏi danh sách, đã lưu rồi thì chỉ ngừng kinh doanh. */
import { CirclePlay, CircleStop, Pencil, Plus, Trash2 } from "lucide-react";
import { CostPrice, RevealAllButton } from "@/components/products/cost-price";
import { DetailCard } from "@/components/products/detail-card";
import { ProductPhoto } from "@/components/products/product-photo";
import { useCostReveal } from "@/components/products/use-cost-reveal";
import { StockButton } from "@/components/stock/stock-button";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { TABLE_CLASS } from "@/components/ui/table";
import { cn, formatMoney, formatNumber } from "@/lib/utils";
import type { Product, ProductDetail } from "@/types/warehouse";

const HEAD_CLASS = "whitespace-nowrap border-b border-zinc-200 bg-zinc-50 px-3 py-2.5 font-medium text-zinc-600";
const CELL_CLASS = "border-b border-zinc-200 px-3 py-2.5";
const PINNED_CLASS = "sticky right-0 shadow-[-1px_0_0_var(--color-zinc-200)]";

interface VariantSectionProps {
  root: ProductDetail;
  onStockChanged?: () => void;
  onCreate: () => void;
  onEdit: (product: Product) => void;
  /** Chỉ có khi sản phẩm chưa lưu. */
  onRemove?: (product: Product) => void;
  /** Chỉ có khi sản phẩm đã lưu. */
  onActiveChange?: (product: Product) => void;
}

export function VariantSection({
  root,
  onStockChanged,
  onCreate,
  onEdit,
  onRemove,
  onActiveChange,
}: VariantSectionProps) {
  const reveal = useCostReveal();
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
                <th scope="col" className={cn(HEAD_CLASS, "w-24 text-right")}>Tồn kho</th>
                <th scope="col" className={cn(HEAD_CLASS, "min-w-28 text-right")}>Giá bán</th>
                <th scope="col" className={cn(HEAD_CLASS, "min-w-28 text-right")}>
                  Giá nhập <RevealAllButton reveal={reveal} />
                </th>
                <th scope="col" className={cn(HEAD_CLASS, PINNED_CLASS, "w-24 text-right")}>Thao tác</th>
              </tr>
            </thead>
            <tbody className="[&>tr:last-child>td]:border-b-0">
              {root.variants.map((variant) => {
                const attributes = root.attributes.flatMap((attribute) =>
                  attribute.values
                    .filter((value) => variant.attribute_value_ids.includes(value.id))
                    .map((value) => ({ id: value.id, name: attribute.name, value: value.value })),
                );
                return (
                  <tr key={variant.id} className="group hover:bg-zinc-50">
                    <td className={CELL_CLASS}>
                      <ProductPhoto name={variant.name} imageUrl={variant.image_url} className="size-9" />
                    </td>
                    <td className={cn(CELL_CLASS, "min-w-40")}>
                      <p className="break-words font-medium">
                        {variant.name} {!variant.is_active && <Badge tone="neutral">Đã ngừng</Badge>}
                      </p>
                      <p className="font-mono text-xs tabular-nums text-zinc-600">{variant.code || "Mã tự cấp"}</p>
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
                    <td className={cn(CELL_CLASS, "whitespace-nowrap text-right tabular-nums")}>
                      {onStockChanged ? (
                        <StockButton shopId={variant.shop_id} product={variant} onChanged={onStockChanged} />
                      ) : variant.has_stock ? (
                        formatNumber(variant.stock)
                      ) : (
                        "—"
                      )}
                      <div className="text-xs text-zinc-600">{variant.unit_name}</div>
                    </td>
                    <td className={cn(CELL_CLASS, "whitespace-nowrap text-right font-medium tabular-nums")}>
                      {formatMoney(variant.sale_price)}
                    </td>
                    <td className={cn(CELL_CLASS, "whitespace-nowrap text-right tabular-nums text-zinc-600")}>
                      <CostPrice product={variant} reveal={reveal} />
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
                      {onRemove && (
                        <Button
                          variant="ghost"
                          size="icon"
                          title="Bỏ"
                          aria-label={`Bỏ biến thể ${variant.name}`}
                          className="hover:bg-rose-50 hover:text-rose-700"
                          onClick={() => onRemove(variant)}
                        >
                          <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
                        </Button>
                      )}
                      {onActiveChange && (
                        <Button
                          variant="ghost"
                          size="icon"
                          title={variant.is_active ? "Ngừng kinh doanh" : "Kinh doanh lại"}
                          aria-label={`${variant.is_active ? "Ngừng kinh doanh" : "Kinh doanh lại"} ${variant.name}`}
                          onClick={() => onActiveChange(variant)}
                        >
                          {variant.is_active ? (
                            <CircleStop className="size-4" strokeWidth={1.75} aria-hidden />
                          ) : (
                            <CirclePlay className="size-4" strokeWidth={1.75} aria-hidden />
                          )}
                        </Button>
                      )}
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
