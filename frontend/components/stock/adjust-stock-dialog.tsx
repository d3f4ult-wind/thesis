"use client";

import { useState } from "react";
import { QuantityField } from "@/components/stock/quantity-field";
import { Button } from "@/components/ui/button";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { useToast } from "@/components/ui/toast";
import { errorMessage, isConflict } from "@/lib/api";
import { adjustStock, parseQuantity, StockChangedError } from "@/lib/stock";
import { formatNumber } from "@/lib/utils";
import type { Product } from "@/types/warehouse";

interface AdjustStockDialogProps {
  shopId: string;
  product: Pick<Product, "id" | "name" | "stock">;
  onSaved: () => void;
  onClose: () => void;
}

export function AdjustStockDialog({ shopId, product, onSaved, onClose }: AdjustStockDialogProps) {
  const showToast = useToast();
  const [currentStock, setCurrentStock] = useState(product.stock);
  const [value, setValue] = useState(String(product.stock));
  const [valueError, setValueError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const target = parseQuantity(value);
  const difference = target === null ? 0 : target - currentStock;

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    if (target === null || difference === 0) return;
    setValueError("");
    setIsSubmitting(true);
    try {
      await adjustStock(shopId, product.id, currentStock, target);
      onSaved();
    } catch (cause) {
      if (cause instanceof StockChangedError) setCurrentStock(cause.currentStock);
      if (isConflict(cause)) setValueError(errorMessage(cause));
      else showToast(errorMessage(cause), "error");
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title="Chỉnh tồn kho" isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <div className="text-sm">
            <p className="break-words font-medium">{product.name}</p>
            <p className="tabular-nums text-zinc-600">Tồn hiện tại: {formatNumber(currentStock)}</p>
          </div>
          <QuantityField
            label="Tồn thực tế"
            data-autofocus
            disabled={isSubmitting}
            value={value}
            error={valueError}
            onChange={setValue}
          />
          <p aria-live="polite" className="text-sm tabular-nums text-zinc-600">
            {target === null
              ? "Nhập số lượng thực tế trong kho."
              : difference === 0
                ? "Số lượng không thay đổi."
                : `Sẽ tạo phiếu ${difference > 0 ? "nhập" : "xuất"} ${formatNumber(Math.abs(difference))}.`}
          </p>
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={isSubmitting} disabled={target === null || difference === 0}>
            Lưu tồn kho
          </Button>
        </OverlayFooter>
      </form>
    </Overlay>
  );
}
