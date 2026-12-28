"use client";

/** Chủ sửa thông tin cửa hàng. Bốn dòng đầu in trên hóa đơn, tên, địa chỉ và mã số thuế in thêm trên sổ doanh thu. */
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { FormError, TextAreaField, TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { errorMessage } from "@/lib/api";
import { updateShop } from "@/lib/shops";
import { validateName, validateTaxCode } from "@/lib/validation";
import type { Shop } from "@/types/warehouse";

interface ShopInfoSheetProps {
  shop: Shop;
  onSaved: () => void;
  onClose: () => void;
}

export function ShopInfoSheet({ shop, onSaved, onClose }: ShopInfoSheetProps) {
  const [values, setValues] = useState({
    name: shop.name,
    description: shop.description ?? "",
    address: shop.address ?? "",
    phone: shop.phone ?? "",
    taxCode: shop.tax_code ?? "",
  });
  const [errors, setErrors] = useState<{ name?: string; taxCode?: string }>({});
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  function change(changes: Partial<typeof values>) {
    setValues((current) => ({ ...current, ...changes }));
  }

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextErrors = {
      name: validateName(values.name, "Tên cửa hàng"),
      taxCode: validateTaxCode(values.taxCode),
    };
    setErrors(nextErrors);
    setError("");
    if (nextErrors.name || nextErrors.taxCode) return;
    setIsSubmitting(true);
    try {
      await updateShop(shop.id, {
        name: values.name.trim(),
        description: values.description.trim(),
        address: values.address.trim(),
        phone: values.phone.trim(),
        tax_code: values.taxCode.trim(),
      });
      onSaved();
    } catch (cause) {
      setError(errorMessage(cause));
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title="Thông tin cửa hàng" placement="right" isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <fieldset disabled={isSubmitting} className="min-w-0 space-y-5">
            <TextField
              label="Tên cửa hàng"
              data-autofocus
              autoComplete="off"
              maxLength={255}
              value={values.name}
              error={errors.name}
              onChange={(event) => change({ name: event.target.value })}
            />
            <TextAreaField
              label="Dòng ngành hàng (in dưới tên quán)"
              rows={2}
              maxLength={500}
              placeholder="Chuyên thiết bị vệ sinh, đồ điện gia dụng"
              value={values.description}
              onChange={(event) => change({ description: event.target.value })}
            />
            <TextField
              label="Địa chỉ"
              autoComplete="off"
              maxLength={255}
              value={values.address}
              onChange={(event) => change({ address: event.target.value })}
            />
            <TextField
              label="Điện thoại (ghi được nhiều số)"
              autoComplete="off"
              maxLength={100}
              placeholder="0912 345 678 - 0987 654 321"
              value={values.phone}
              onChange={(event) => change({ phone: event.target.value })}
            />
            <TextField
              label="Mã số thuế"
              inputMode="numeric"
              autoComplete="off"
              maxLength={14}
              value={values.taxCode}
              error={errors.taxCode}
              onChange={(event) => change({ taxCode: event.target.value })}
              className="tabular-nums"
            />
            <p className="text-sm text-zinc-600">Ô nào bỏ trống thì hóa đơn in dòng chấm để ghi tay.</p>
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
