"use client";

import { useRef, useState } from "react";
import { AddProductCombobox } from "@/components/sales/add-product-combobox";
import { hasIncompleteDate, OrderEditor } from "@/components/sales/order-editor";
import { OrderStatusBadge } from "@/components/sales/order-status-badge";
import { Button } from "@/components/ui/button";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { addProduct, draftError, toDraft, toRequest, updateSaleOrder } from "@/lib/sales";
import { formatDateTime } from "@/lib/utils";
import type { SaleOrder } from "@/types/sale";

interface OrderSheetProps {
  shopId: string;
  order: SaleOrder;
  onSaved: () => void;
  onClose: () => void;
}

export function OrderSheet({ shopId, order, onSaved, onClose }: OrderSheetProps) {
  const showToast = useToast();
  const editorRef = useRef<HTMLFieldSetElement>(null);
  const [draft, setDraft] = useState(() => toDraft(order));
  const [isSubmitting, setIsSubmitting] = useState(false);
  const isReadOnly = order.status === "CANCELLED";

  async function handleSave() {
    const error =
      !draft.createdAt || hasIncompleteDate(editorRef.current)
        ? "Vui lòng nhập đủ ngày và giờ tạo đơn."
        : draftError(draft);
    if (error) {
      showToast(error, "error");
      return;
    }
    setIsSubmitting(true);
    try {
      const body = toRequest(draft);
      if (draft.createdAt === toDraft(order).createdAt) delete body.created_at;
      await updateSaleOrder(shopId, order.id, body);
      onSaved();
    } catch (cause) {
      showToast(errorMessage(cause), "error");
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title={`Đơn hàng ${order.code}`} placement="wide" isBusy={isSubmitting} onClose={onClose}>
      <OverlayBody>
        <div className="flex flex-wrap items-center gap-x-4 gap-y-2 text-sm tabular-nums text-zinc-600">
          <OrderStatusBadge status={order.status} />
          <span>{formatDateTime(order.created_at)}</span>
          <span>Người tạo {order.account_name} ({order.account_phone})</span>
        </div>
        <fieldset ref={editorRef} disabled={isSubmitting} className="min-w-0">
          <OrderEditor
            shopId={shopId}
            draft={draft}
            isReadOnly={isReadOnly}
            emptyMessage="Chưa có sản phẩm. Gõ vào ô bên dưới để thêm sản phẩm."
            addProduct={
              !isReadOnly && (
                <AddProductCombobox
                  shopId={shopId}
                  onSelect={(product) =>
                    setDraft((current) => ({ ...current, lines: addProduct(current.lines, product, order.products) }))
                  }
                />
              )
            }
            onChange={setDraft}
          />
        </fieldset>
      </OverlayBody>
      <OverlayFooter>
        <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
          Đóng
        </Button>
        {!isReadOnly && (
          <Button loading={isSubmitting} onClick={handleSave}>
            Lưu đơn
          </Button>
        )}
      </OverlayFooter>
    </Overlay>
  );
}
