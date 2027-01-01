"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { createCustomer, updateCustomer } from "@/lib/customers";
import { validateName } from "@/lib/validation";
import type { Customer } from "@/types/customer";

interface CustomerDialogProps {
  shopId: string;
  customer?: Customer;
  initialName?: string;
  onSaved: (customer: Customer) => void;
  onClose: () => void;
}

export function CustomerDialog({ shopId, customer, initialName = "", onSaved, onClose }: CustomerDialogProps) {
  const showToast = useToast();
  const [name, setName] = useState(customer?.name ?? initialName);
  const [code, setCode] = useState(customer?.code ?? "");
  const [phone, setPhone] = useState(customer?.phone ?? "");
  const [nameError, setNameError] = useState<string>();
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const error = validateName(name, "Tên khách hàng");
    setNameError(error);
    if (error) return;
    setIsSubmitting(true);
    try {
      const body = { name: name.trim(), code: code.trim() || null, phone: phone.trim() || null };
      onSaved(customer ? await updateCustomer(shopId, customer.id, body) : await createCustomer(shopId, body));
    } catch (cause) {
      showToast(errorMessage(cause), "error");
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title={customer ? "Sửa khách hàng" : "Thêm khách hàng"} isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <TextField
            label="Tên khách hàng"
            data-autofocus
            disabled={isSubmitting}
            value={name}
            error={nameError}
            onChange={(event) => setName(event.target.value)}
          />
          <TextField
            label="Mã khách hàng"
            placeholder={customer ? "Để trống để giữ mã cũ" : "Để trống để tự tạo mã"}
            maxLength={64}
            disabled={isSubmitting}
            value={code}
            onChange={(event) => setCode(event.target.value)}
          />
          <TextField
            label="Số điện thoại (không bắt buộc)"
            maxLength={15}
            disabled={isSubmitting}
            value={phone}
            onChange={(event) => setPhone(event.target.value)}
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
