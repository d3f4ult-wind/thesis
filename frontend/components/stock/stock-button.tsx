"use client";

import { useState } from "react";
import { Pencil } from "lucide-react";
import { AdjustStockDialog } from "@/components/stock/adjust-stock-dialog";
import { Button } from "@/components/ui/button";
import { useToast } from "@/components/ui/toast";
import { cn, formatNumber } from "@/lib/utils";
import type { Product } from "@/types/warehouse";

interface StockButtonProps {
  shopId: string;
  product: Pick<Product, "id" | "name" | "has_stock" | "stock">;
  onChanged: () => void;
}

export function StockButton({ shopId, product, onChanged }: StockButtonProps) {
  const showToast = useToast();
  const [isOpen, setIsOpen] = useState(false);

  if (!product.has_stock) return <span className="text-zinc-600">—</span>;

  return (
    <>
      <Button
        variant="ghost"
        title="Chỉnh tồn kho"
        aria-label={`Chỉnh tồn kho ${product.name}, hiện có ${formatNumber(product.stock)}`}
        className={cn("h-8 gap-1.5 px-2 text-sm tabular-nums", product.stock <= 0 ? "text-rose-700" : "text-zinc-900")}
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
            showToast(`Đã cập nhật tồn kho ${product.name}.`);
            onChanged();
          }}
          onClose={() => setIsOpen(false)}
        />
      )}
    </>
  );
}
