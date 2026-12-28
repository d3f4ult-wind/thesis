"use client";

/**
 * KIỂM KÊ MỘT MÓN: gõ số đếm được trên kệ, máy tự tính thừa thiếu và ghi một dòng vào sổ kho.
 *
 * Gửi kèm "tồn đang hiện trên màn hình lúc đếm". Trong lúc đếm mà máy khác vừa bán thì máy chủ từ chối và báo tồn mới,
 * nếu không thì số vừa bán sẽ bị ghi đè mất.
 */
import { useState } from "react";
import { QuantityField } from "@/components/stock/quantity-field";
import { Button } from "@/components/ui/button";
import { FormError, TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { errorMessage, isConflict } from "@/lib/api";
import { getProduct } from "@/lib/products";
import { adjustStock, parseQuantity } from "@/lib/stock";
import { formatNumber } from "@/lib/utils";
import type { Product } from "@/types/warehouse";

interface AdjustStockDialogProps {
  shopId: string;
  product: Pick<Product, "id" | "name" | "stock" | "unit_name">;
  onSaved: () => void;
  onClose: () => void;
}

export function AdjustStockDialog({ shopId, product, onSaved, onClose }: AdjustStockDialogProps) {
  const [currentStock, setCurrentStock] = useState(product.stock);
  const [value, setValue] = useState("");
  const [note, setNote] = useState("");
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const actual = parseQuantity(value);
  // Làm tròn 2 số lẻ vì máy tính trừ số lẻ hay dư đuôi: 2,3 - 2 = 0,2999999
  const difference = actual === null ? 0 : Math.round((actual - currentStock) * 100) / 100;

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    if (actual === null || difference === 0) return;
    setError("");
    setIsSubmitting(true);
    try {
      await adjustStock(shopId, {
        product_id: product.id,
        actual_stock: actual,
        expected_stock: currentStock,
        note: note.trim(),
      });
      onSaved();
    } catch (cause) {
      setError(errorMessage(cause));
      if (isConflict(cause)) await reloadStock();
      setIsSubmitting(false);
    }
  }

  /** Có máy khác vừa bán hoặc nhập: lấy tồn mới để người kiểm kê đếm lại cho đúng. */
  async function reloadStock() {
    try {
      setCurrentStock((await getProduct(shopId, product.id)).product.stock);
    } catch {
      // Không tải được thì giữ số cũ, lần lưu sau máy chủ vẫn từ chối nếu số đã đổi
    }
  }

  return (
    <Overlay title="Kiểm kê" isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <div className="text-sm">
            <p className="break-words font-medium">{product.name}</p>
            <p className="tabular-nums text-zinc-600">
              Tồn trên máy: {formatNumber(currentStock)} {product.unit_name}
            </p>
          </div>
          <QuantityField
            label={`Số đếm được (${product.unit_name})`}
            data-autofocus
            disabled={isSubmitting}
            value={value}
            onChange={setValue}
          />
          <TextField
            label="Ghi chú (không bắt buộc)"
            maxLength={255}
            placeholder="Ví dụ: vỡ 2 cái lúc bốc hàng"
            disabled={isSubmitting}
            value={note}
            onChange={(event) => setNote(event.target.value)}
          />
          <p aria-live="polite" className="text-sm tabular-nums text-zinc-600">
            {actual === null
              ? "Đếm trên kệ được bao nhiêu thì gõ bấy nhiêu."
              : difference === 0
                ? "Khớp với máy, không cần ghi gì."
                : difference > 0
                  ? `Thừa ${formatNumber(difference)} so với máy, sổ kho sẽ cộng thêm.`
                  : `Thiếu ${formatNumber(-difference)} so với máy, sổ kho sẽ trừ bớt.`}
          </p>
          <FormError message={error} />
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Đóng
          </Button>
          <Button type="submit" loading={isSubmitting} disabled={actual === null || difference === 0}>
            Lưu kiểm kê
          </Button>
        </OverlayFooter>
      </form>
    </Overlay>
  );
}
