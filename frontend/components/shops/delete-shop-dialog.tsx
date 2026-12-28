"use client";

/** Xóa cửa hàng tạo nhầm. Máy chủ chỉ cho xóa cửa hàng còn trống, có sản phẩm hay đơn hàng rồi thì từ chối. */
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import type { Shop } from "@/types/warehouse";

interface DeleteShopDialogProps {
  shop: Shop;
  onConfirm: () => Promise<void>;
  onClose: () => void;
}

export function DeleteShopDialog({ shop, onConfirm, onClose }: DeleteShopDialogProps) {
  const showToast = useToast();
  const [name, setName] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const isMatched = name.trim() === shop.name.trim();

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    if (!isMatched) return;
    setIsSubmitting(true);
    try {
      await onConfirm();
    } catch (cause) {
      showToast(errorMessage(cause), "error");
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title="Xóa cửa hàng" isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <p className="text-sm text-zinc-600">
            Chỉ xóa được <span className="break-words font-medium text-zinc-900">{shop.name}</span> khi cửa hàng chưa có
            sản phẩm, đơn hàng hay dòng sổ kho nào. Xóa rồi không khôi phục được.
          </p>
          <TextField
            label="Nhập lại tên cửa hàng để xác nhận"
            autoComplete="off"
            data-autofocus
            disabled={isSubmitting}
            value={name}
            onChange={(event) => setName(event.target.value)}
          />
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" variant="danger" loading={isSubmitting} disabled={!isMatched}>
            Xóa cửa hàng
          </Button>
        </OverlayFooter>
      </form>
    </Overlay>
  );
}
