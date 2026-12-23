"use client";

import { useState } from "react";
import { DetailCard } from "@/components/products/detail-card";
import { keepExistingRows } from "@/components/products/product-draft";
import { ProductFields } from "@/components/products/product-fields";
import {
  hasErrors,
  toProductForm,
  toProductRequest,
  validateProductForm,
  type ProductFormErrors,
  type ProductFormValues,
} from "@/components/products/product-form";
import { Button } from "@/components/ui/button";
import { FormError } from "@/components/ui/field";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { updateProduct } from "@/lib/products";
import type { ProductCategory, ProductDetail } from "@/types/warehouse";

interface ProductInfoSectionProps {
  shopId: string;
  root: ProductDetail;
  categories: ProductCategory[];
  onChanged: () => void;
}

export function ProductInfoSection({ shopId, root, categories, onChanged }: ProductInfoSectionProps) {
  const { product } = root;
  const showToast = useToast();
  const [saved, setSaved] = useState(() => toProductForm(product, root.attributes));
  const [form, setForm] = useState(saved);
  const [errors, setErrors] = useState<ProductFormErrors>({});
  const [error, setError] = useState("");
  const [isUploading, setIsUploading] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const values: ProductFormValues = {
    ...form,
    attributeRows: keepExistingRows(form.attributeRows, root.attributes),
    unitId: root.units.find((unit) => !unit.parent_id)?.id ?? "",
  };
  const hasValueFields = root.variants.length === 0 || values.attributeRows.length > 0;
  const isChanged = JSON.stringify(form) !== JSON.stringify(saved);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextErrors = validateProductForm(values);
    setErrors(nextErrors);
    setError("");
    if (hasErrors(nextErrors) || isUploading) return;
    setIsSubmitting(true);
    try {
      const next = toProductForm(
        await updateProduct(shopId, product.id, toProductRequest(values)),
        root.attributes,
      );
      setSaved(next);
      setForm(next);
      showToast("Đã lưu thông tin sản phẩm.");
      onChanged();
    } catch (cause) {
      setError(errorMessage(cause));
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <DetailCard title="Thông tin chung">
      <form noValidate onSubmit={handleSubmit}>
        <fieldset disabled={isSubmitting} className="space-y-5 p-4">
          <FormError message={error} />
          <ProductFields
            shopId={shopId}
            values={values}
            errors={errors}
            categories={categories}
            attributes={hasValueFields ? root.attributes : []}
            isUploading={isUploading}
            onUploadingChange={setIsUploading}
            onChange={(changes) => setForm((current) => ({ ...current, ...changes }))}
          />
        </fieldset>
        <div className="flex justify-end gap-2 border-t border-zinc-200 px-4 py-3">
          {isChanged && (
            <Button
              variant="outline"
              disabled={isSubmitting || isUploading}
              onClick={() => {
                setForm(saved);
                setErrors({});
                setError("");
              }}
            >
              Bỏ thay đổi
            </Button>
          )}
          <Button type="submit" loading={isSubmitting} disabled={!isChanged || isUploading}>
            Lưu thông tin
          </Button>
        </div>
      </form>
    </DetailCard>
  );
}
