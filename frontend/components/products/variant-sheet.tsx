"use client";

import { useState } from "react";
import { ProductFields } from "@/components/products/product-fields";
import {
  hasErrors,
  selectedValueNames,
  toProductForm,
  validateProductForm,
  type ProductFormErrors,
  type ProductFormValues,
} from "@/components/products/product-form";
import { Button } from "@/components/ui/button";
import { FormError } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { errorMessage } from "@/lib/api";
import type { Product, ProductDetail } from "@/types/warehouse";

interface VariantSheetProps {
  shopId: string;
  root: ProductDetail;
  variant?: Product;
  onSubmit: (values: ProductFormValues) => Promise<void>;
  onClose: () => void;
}

function toInitialValues(root: ProductDetail, variant?: Product): ProductFormValues {
  if (variant) return toProductForm(variant, root.attributes);
  return { ...toProductForm(root.product, []), code: "", description: "", unitId: "", imageUrl: null };
}

export function VariantSheet({ shopId, root, variant, onSubmit, onClose }: VariantSheetProps) {
  const [form, setForm] = useState(() => toInitialValues(root, variant));
  const [isNameEdited, setIsNameEdited] = useState(Boolean(variant));
  const [errors, setErrors] = useState<ProductFormErrors>({});
  const [error, setError] = useState("");
  const [isUploading, setIsUploading] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const valueNames = selectedValueNames(
    root.attributes,
    form.attributeRows.map((row) => row.valueId),
  );
  const values = isNameEdited
    ? form
    : { ...form, name: [root.product.name, ...valueNames].filter(Boolean).join(" - ") };
  const submitLabel = variant ? "Lưu biến thể" : "Thêm biến thể";

  function handleChange(changes: Partial<ProductFormValues>) {
    if (changes.name !== undefined) setIsNameEdited(true);
    setForm((current) => ({ ...current, ...changes }));
  }

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextErrors = validateProductForm(values);
    setErrors(nextErrors);
    setError("");
    if (hasErrors(nextErrors) || isUploading) return;
    setIsSubmitting(true);
    try {
      await onSubmit(values);
    } catch (cause) {
      setError(errorMessage(cause));
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay
      title={variant ? "Sửa biến thể" : "Thêm biến thể"}
      placement="right"
      isBusy={isSubmitting}
      onClose={onClose}
    >
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <FormError message={error} />
          <ProductFields
            shopId={shopId}
            values={values}
            errors={errors}
            attributes={root.attributes}
            units={root.units}
            isVariant
            isUploading={isUploading}
            onUploadingChange={setIsUploading}
            onChange={handleChange}
          />
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={isSubmitting} disabled={isUploading}>
            {submitLabel}
          </Button>
        </OverlayFooter>
      </form>
    </Overlay>
  );
}
