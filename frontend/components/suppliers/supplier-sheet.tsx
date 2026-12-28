"use client";

/** Form thêm và sửa một nhà phân phối. Chỉ tên là bắt buộc. */
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { FormError, TextAreaField, TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { errorMessage } from "@/lib/api";
import { createSupplier, updateSupplier } from "@/lib/suppliers";
import { validateContactPhone, validateName } from "@/lib/validation";
import type { Supplier } from "@/types/warehouse";

interface SupplierSheetProps {
  shopId: string;
  /** null là thêm mới. */
  supplier: Supplier | null;
  onSaved: (supplier: Supplier) => void;
  onClose: () => void;
}

export function SupplierSheet({ shopId, supplier, onSaved, onClose }: SupplierSheetProps) {
  const [values, setValues] = useState({
    name: supplier?.name ?? "",
    phone: supplier?.phone ?? "",
    address: supplier?.address ?? "",
    note: supplier?.note ?? "",
  });
  const [errors, setErrors] = useState<{ name?: string; phone?: string }>({});
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  function change(changes: Partial<typeof values>) {
    setValues((current) => ({ ...current, ...changes }));
  }

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextErrors = {
      name: validateName(values.name, "Tên nhà phân phối"),
      phone: validateContactPhone(values.phone),
    };
    setErrors(nextErrors);
    setError("");
    if (nextErrors.name || nextErrors.phone) return;
    setIsSubmitting(true);
    const body = {
      name: values.name.trim(),
      phone: values.phone.trim(),
      address: values.address.trim(),
      note: values.note.trim(),
    };
    try {
      onSaved(supplier ? await updateSupplier(shopId, supplier.id, body) : await createSupplier(shopId, body));
    } catch (cause) {
      setError(errorMessage(cause));
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay
      title={supplier ? "Sửa nhà phân phối" : "Thêm nhà phân phối"}
      placement="right"
      isBusy={isSubmitting}
      onClose={onClose}
    >
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <fieldset disabled={isSubmitting} className="min-w-0 space-y-5">
            <TextField
              label="Tên nhà phân phối"
              data-autofocus
              autoComplete="off"
              maxLength={255}
              value={values.name}
              error={errors.name}
              onChange={(event) => change({ name: event.target.value })}
            />
            <TextField
              label="Điện thoại"
              type="tel"
              autoComplete="off"
              maxLength={20}
              value={values.phone}
              error={errors.phone}
              onChange={(event) => change({ phone: event.target.value })}
              className="tabular-nums"
            />
            <TextField
              label="Địa chỉ"
              autoComplete="off"
              maxLength={255}
              value={values.address}
              onChange={(event) => change({ address: event.target.value })}
            />
            <TextAreaField
              label="Ghi chú"
              rows={3}
              maxLength={255}
              placeholder="Ví dụ: chuyên bồn cầu, giao thứ 3 và thứ 6"
              value={values.note}
              onChange={(event) => change({ note: event.target.value })}
            />
            <FormError message={error} />
          </fieldset>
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
