"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { FormError, TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { errorMessage } from "@/lib/api";
import type { Shop } from "@/types/warehouse";

interface DeleteShopDialogProps {
  shop: Shop;
  onConfirm: () => Promise<void>;
  onClose: () => void;
}

export function DeleteShopDialog({ shop, onConfirm, onClose }: DeleteShopDialogProps) {
  const [name, setName] = useState("");
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const isMatched = name.trim() === shop.name.trim();

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    if (!isMatched) return;
    setError("");
    setIsSubmitting(true);
    try {
      await onConfirm();
    } catch (cause) {
      setError(errorMessage(cause));
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title="Xóa cửa hàng" isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <FormError message={error} />
          <p className="text-sm text-zinc-600">
            Toàn bộ sản phẩm, danh mục và lịch sử của{" "}
            <span className="break-words font-medium text-zinc-900">{shop.name}</span> sẽ bị xóa vĩnh viễn và không thể
            khôi phục.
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
