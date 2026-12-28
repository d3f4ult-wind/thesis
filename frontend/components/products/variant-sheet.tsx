"use client";

/** Cửa sổ thêm hoặc sửa một biến thể, ví dụ cùng mẫu vòi sen nhưng loại dài 1 mét và loại 1 mét 2. */
import { useState } from "react";
import { BelowCostDialog } from "@/components/products/below-cost-dialog";
import { ProductFields } from "@/components/products/product-fields";
import {
  EMPTY_PRODUCT_FORM,
  hasErrors,
  isBelowCost,
  selectedValueNames,
  toProductForm,
  validateProductForm,
  type ProductFormErrors,
  type ProductFormValues,
} from "@/components/products/product-form";
import { Button } from "@/components/ui/button";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { toQuantityText } from "@/lib/stock";
import type { Product, ProductDetail, Supplier } from "@/types/warehouse";

interface VariantSheetProps {
  shopId: string;
  root: ProductDetail;
  suppliers: Supplier[];
  variant?: Product;
  hasInitialStock: boolean;
  isCostHidden?: boolean;
  onSubmit: (values: ProductFormValues) => Promise<void>;
  onClose: () => void;
}

function toInitialValues(root: ProductDetail, hasInitialStock: boolean, variant?: Product): ProductFormValues {
  if (variant) {
    const stock = hasInitialStock && variant.stock !== 0 ? toQuantityText(variant.stock) : "";
    return { ...toProductForm(variant, root.attributes), stock };
  }
  // Biến thể mới lấy sẵn giá, đơn vị, nhà phân phối của sản phẩm gốc, chỉ sửa chỗ khác nhau
  const { name, categoryId, supplierId, unitName, salePrice, costPrice } = toProductForm(root.product, []);
  return { ...EMPTY_PRODUCT_FORM, name, categoryId, supplierId, unitName, salePrice, costPrice };
}

export function VariantSheet({
  shopId,
  root,
  suppliers,
  variant,
  hasInitialStock,
  isCostHidden,
  onSubmit,
  onClose,
}: VariantSheetProps) {
  const showToast = useToast();
  const [form, setForm] = useState(() => toInitialValues(root, hasInitialStock, variant));
  const [isNameEdited, setIsNameEdited] = useState(Boolean(variant));
  const [errors, setErrors] = useState<ProductFormErrors>({});
  const [isUploading, setIsUploading] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isAskingBelowCost, setIsAskingBelowCost] = useState(false);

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

  function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextErrors = validateProductForm(values);
    setErrors(nextErrors);
    if (hasErrors(nextErrors) || isUploading) return;
    if (isBelowCost(values)) setIsAskingBelowCost(true);
    else void save();
  }

  async function save() {
    setIsAskingBelowCost(false);
    setIsSubmitting(true);
    try {
      await onSubmit(values);
    } catch (cause) {
      showToast(errorMessage(cause), "error");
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
          <ProductFields
            shopId={shopId}
            values={values}
            errors={errors}
            suppliers={suppliers}
            attributes={root.attributes}
            isVariant
            hasInitialStock={hasInitialStock}
            isCostHidden={isCostHidden}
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
      {isAskingBelowCost && (
        <BelowCostDialog
          salePrice={Number(values.salePrice)}
          onConfirm={save}
          onClose={() => setIsAskingBelowCost(false)}
        />
      )}
    </Overlay>
  );
}
