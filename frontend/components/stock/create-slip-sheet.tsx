"use client";

import { useState } from "react";
import { QuantityField } from "@/components/stock/quantity-field";
import { StockProductPicker } from "@/components/stock/stock-product-picker";
import { Button } from "@/components/ui/button";
import { TextAreaField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { useToast } from "@/components/ui/toast";
import { errorMessage, isConflict } from "@/lib/api";
import { createStockSlip, MAX_STOCK_AMOUNT, type StockKind } from "@/lib/stock";
import { formatNumber } from "@/lib/utils";
import type { StockItem } from "@/types/warehouse";

interface CreateSlipSheetProps {
  shopId: string;
  kind: StockKind;
  onSaved: () => void;
  onClose: () => void;
}

export function CreateSlipSheet({ shopId, kind, onSaved, onClose }: CreateSlipSheetProps) {
  const showToast = useToast();
  const [item, setItem] = useState<StockItem | null>(null);
  const [amount, setAmount] = useState("");
  const [note, setNote] = useState("");
  const [amountError, setAmountError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const quantity = Number(amount);
  const nextStock = item && item.stock + (kind === "import" ? quantity : -quantity);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextAmountError =
      quantity < 1 || quantity > MAX_STOCK_AMOUNT
        ? `Số lượng phải từ 1 đến ${formatNumber(MAX_STOCK_AMOUNT)}.`
        : "";
    setAmountError(nextAmountError);
    if (!item) showToast("Vui lòng chọn sản phẩm.", "error");
    if (!item || nextAmountError) return;
    setIsSubmitting(true);
    try {
      await createStockSlip(shopId, kind, {
        product_id: item.product_id,
        amount: quantity,
        note: note.trim() || null,
      });
      onSaved();
    } catch (cause) {
      if (isConflict(cause)) setAmountError(errorMessage(cause));
      else showToast(errorMessage(cause), "error");
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay
      title={kind === "import" ? "Tạo phiếu nhập" : "Tạo phiếu xuất"}
      placement="right"
      isBusy={isSubmitting}
      onClose={onClose}
    >
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <fieldset disabled={isSubmitting} className="min-w-0 space-y-5">
            <StockProductPicker shopId={shopId} selected={item} onSelect={setItem} />
            <QuantityField
              label={item?.unit_name ? `Số lượng (${item.unit_name})` : "Số lượng"}
              isUnsigned
              value={amount}
              error={amountError}
              onChange={setAmount}
            />
            <TextAreaField
              label="Ghi chú"
              rows={3}
              maxLength={255}
              value={note}
              onChange={(event) => setNote(event.target.value)}
            />
            {item && nextStock !== null && (
              <p aria-live="polite" className="text-sm tabular-nums text-zinc-600">
                {item.product_name}: tồn {formatNumber(item.stock)} → {formatNumber(nextStock)}
              </p>
            )}
          </fieldset>
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={isSubmitting}>
            {kind === "import" ? "Nhập kho" : "Xuất kho"}
          </Button>
        </OverlayFooter>
      </form>
    </Overlay>
  );
}
