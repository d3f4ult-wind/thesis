"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { validateAddress, validateName } from "@/lib/validation";
import type { Shop, ShopInfoRequest } from "@/types/warehouse";

interface ShopInfoDialogProps {
  shop: Shop;
  onSubmit: (body: ShopInfoRequest) => Promise<void>;
  onClose: () => void;
}

export function ShopInfoDialog({ shop, onSubmit, onClose }: ShopInfoDialogProps) {
  const showToast = useToast();
  const [name, setName] = useState(shop.name);
  const [address, setAddress] = useState(shop.address ?? "");
  const [errors, setErrors] = useState<{ name?: string; address?: string }>({});
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextErrors = { name: validateName(name, "Tên cửa hàng"), address: validateAddress(address) };
    setErrors(nextErrors);
    if (nextErrors.name || nextErrors.address) return;
    setIsSubmitting(true);
    try {
      await onSubmit({ name: name.trim(), address: address.trim() || null });
    } catch (cause) {
      showToast(errorMessage(cause), "error");
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title="Thông tin cửa hàng" isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <TextField
            label="Tên cửa hàng"
            data-autofocus
            disabled={isSubmitting}
            value={name}
            error={errors.name}
            onChange={(event) => setName(event.target.value)}
          />
          <TextField
            label="Địa chỉ (không bắt buộc)"
            disabled={isSubmitting}
            value={address}
            error={errors.address}
            onChange={(event) => setAddress(event.target.value)}
          />
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={isSubmitting}>
            Lưu
          </Button>
        </OverlayFooter>
      </form>
    </Overlay>
  );
}
