"use client";

/** Số tồn trong bảng sản phẩm. Chủ bấm vào để kiểm kê nhanh, nhân viên chỉ xem. */
import { useState } from "react";
import { Pencil } from "lucide-react";
import { useShop } from "@/components/shops/shop-context";
import { AdjustStockDialog } from "@/components/stock/adjust-stock-dialog";
import { Button } from "@/components/ui/button";
import { useToast } from "@/components/ui/toast";
import { isLowStock } from "@/lib/stock";
import { cn, formatNumber } from "@/lib/utils";
import type { Product } from "@/types/warehouse";

interface StockButtonProps {
  shopId: string;
  product: Pick<Product, "id" | "name" | "has_stock" | "stock" | "min_stock" | "unit_name">;
  onChanged: () => void;
}

export function StockButton({ shopId, product, onChanged }: StockButtonProps) {
  const { isManager } = useShop();
  const showToast = useToast();
  const [isOpen, setIsOpen] = useState(false);

  if (!product.has_stock) return <span className="text-zinc-600">—</span>;

  // Dấu ! để thắng màu xám có sẵn của Button
  const tone = product.stock <= 0 ? "text-rose-700!" : isLowStock(product) ? "text-amber-700!" : "text-zinc-900!";
  if (!isManager) return <span className={cn("tabular-nums", tone)}>{formatNumber(product.stock)}</span>;

  return (
    <>
      <Button
        variant="ghost"
        title="Kiểm kê món này"
        aria-label={`Kiểm kê ${product.name}, trên máy còn ${formatNumber(product.stock)}`}
        className={cn("h-8 gap-1.5 px-2 text-sm tabular-nums", tone)}
        onClick={() => setIsOpen(true)}
      >
        {formatNumber(product.stock)}
        <Pencil className="size-3.5 text-zinc-400" strokeWidth={1.75} aria-hidden />
      </Button>
      {isOpen && (
        <AdjustStockDialog
          shopId={shopId}
          product={product}
          onSaved={() => {
            setIsOpen(false);
            showToast(`Đã kiểm kê ${product.name}.`);
            onChanged();
          }}
          onClose={() => setIsOpen(false)}
        />
      )}
    </>
  );
}
