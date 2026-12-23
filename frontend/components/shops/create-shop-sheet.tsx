"use client";

import { useState } from "react";
import { OwnerPicker } from "@/components/shops/owner-picker";
import { Button } from "@/components/ui/button";
import { FormError, TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { errorMessage } from "@/lib/api";
import { createShop } from "@/lib/shops";
import { validateName } from "@/lib/validation";
import type { Account } from "@/types/account";
import type { Shop } from "@/types/warehouse";

interface CreateShopSheetProps {
  onClose: () => void;
  onCreated: (shop: Shop) => void;
}

export function CreateShopSheet({ onClose, onCreated }: CreateShopSheetProps) {
  const [name, setName] = useState("");
  const [owner, setOwner] = useState<Account | null>(null);
  const [errors, setErrors] = useState<{ name?: string; owner?: string }>({});
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextErrors = {
      name: validateName(name, "Tên cửa hàng"),
      owner: owner ? undefined : "Vui lòng chọn chủ cửa hàng.",
    };
    setErrors(nextErrors);
    setError("");
    if (nextErrors.name || !owner) return;

    setIsSubmitting(true);
    try {
      onCreated(await createShop({ name: name.trim(), owner_id: owner.id }));
    } catch (cause) {
      setError(errorMessage(cause));
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title="Thêm cửa hàng" placement="right" isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <FormError message={error} />
          <TextField
            label="Tên cửa hàng"
            autoComplete="off"
            data-autofocus
            disabled={isSubmitting}
            value={name}
            error={errors.name}
            onChange={(event) => {
              setName(event.target.value);
              setErrors((current) => ({ ...current, name: undefined }));
            }}
          />
          <OwnerPicker
            value={owner}
            error={errors.owner}
            disabled={isSubmitting}
            onChange={(account) => {
              setOwner(account);
              setErrors((current) => ({ ...current, owner: undefined }));
            }}
          />
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={isSubmitting}>
            Thêm cửa hàng
          </Button>
        </OverlayFooter>
      </form>
    </Overlay>
  );
}
