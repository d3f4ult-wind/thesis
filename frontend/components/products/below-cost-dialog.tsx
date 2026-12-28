"use client";

/** Hỏi lại khi giá bán thấp hơn giá nhập. Không in giá nhập ra đây, vì có thể khách đang đứng cạnh. */
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { formatMoney } from "@/lib/utils";

interface BelowCostDialogProps {
  salePrice: number;
  onConfirm: () => Promise<void>;
  onClose: () => void;
}

export function BelowCostDialog({ salePrice, onConfirm, onClose }: BelowCostDialogProps) {
  return (
    <ConfirmDialog
      title="Giá bán thấp hơn giá nhập"
      description={`Giá bán ${formatMoney(salePrice)} đang thấp hơn giá nhập, bán món này sẽ bị lỗ. Nếu là hàng xả thì cứ lưu, còn gõ nhầm thì quay lại sửa.`}
      confirmLabel="Vẫn lưu"
      onConfirm={onConfirm}
      onClose={onClose}
    />
  );
}
