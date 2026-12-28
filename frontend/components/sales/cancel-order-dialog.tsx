"use client";

/**
 * HỦY ĐƠN, chỉ chủ thấy. Hỏi hai lần vì hủy rồi không khôi phục được, muốn bán lại thì phải lập đơn mới.
 * Lần một nói hậu quả và cho ghi lý do, lần hai mới có nút đỏ hủy thật.
 */
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { FormError, TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { errorMessage } from "@/lib/api";
import { cancelSaleOrder } from "@/lib/sales";
import { formatMoney, formatNumber } from "@/lib/utils";
import type { SaleOrder } from "@/types/sale";

interface CancelOrderDialogProps {
  shopId: string;
  order: SaleOrder;
  onCancelled: (order: SaleOrder) => void;
  onClose: () => void;
}

export function CancelOrderDialog({ shopId, order, onCancelled, onClose }: CancelOrderDialogProps) {
  const [reason, setReason] = useState("");
  const [isConfirming, setIsConfirming] = useState(false);
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleCancel() {
    setIsSubmitting(true);
    setError("");
    try {
      onCancelled(await cancelSaleOrder(shopId, order.id, reason.trim()));
    } catch (cause) {
      setError(errorMessage(cause));
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title={`Hủy đơn ${order.code}`} isBusy={isSubmitting} onClose={onClose}>
      <OverlayBody>
        {isConfirming ? (
          <p className="text-sm">
            Chắc chắn hủy đơn <strong>{order.code}</strong>, tổng <strong>{formatMoney(order.total_amount)}</strong>? Hủy
            rồi không khôi phục được.
          </p>
        ) : (
          <>
            <div className="space-y-2 text-sm text-zinc-600">
              <p>Hủy đơn thì các món sau được cộng lại vào kho:</p>
              <ul className="list-inside list-disc">
                {order.products.map((product) => (
                  <li key={product.id} className="break-words">
                    {product.product_name}: {formatNumber(product.product_quantity)} {product.product_unit_name}
                  </li>
                ))}
              </ul>
              <p>Đơn không còn tính vào doanh thu, nhưng vẫn xem lại được trong danh sách.</p>
              {order.paid_amount > 0 && (
                <p className="font-medium text-amber-800">
                  Khách đã trả {formatMoney(order.paid_amount)}, nhớ trả lại tiền cho khách.
                </p>
              )}
            </div>
            <TextField
              label="Lý do (không bắt buộc)"
              maxLength={255}
              placeholder="Ví dụ: khách trả lại hàng"
              value={reason}
              onChange={(event) => setReason(event.target.value)}
            />
          </>
        )}
        <FormError message={error} />
      </OverlayBody>
      <OverlayFooter>
        <Button variant="outline" disabled={isSubmitting} onClick={isConfirming ? () => setIsConfirming(false) : onClose}>
          {isConfirming ? "Quay lại" : "Giữ đơn"}
        </Button>
        {isConfirming ? (
          <Button variant="danger" loading={isSubmitting} onClick={handleCancel}>
            Hủy đơn này
          </Button>
        ) : (
          <Button variant="danger" onClick={() => setIsConfirming(true)}>
            Tiếp tục hủy
          </Button>
        )}
      </OverlayFooter>
    </Overlay>
  );
}
