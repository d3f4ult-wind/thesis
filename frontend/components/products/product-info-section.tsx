"use client";

/**
 * THÔNG TIN CHUNG của sản phẩm, sửa ngay trên trang chi tiết.
 *
 * Form gửi kèm giá đang hiện lúc mở trang. Trong lúc đó có người vừa nhập hàng làm giá nhập đổi thì máy chủ từ chối,
 * form tự lấy giá mới và nhắc xem lại. Không có bước này thì giá cũ trong form sẽ đè mất giá mới.
 */
import { useState } from "react";
import { BelowCostDialog } from "@/components/products/below-cost-dialog";
import { DetailCard } from "@/components/products/detail-card";
import { keepExistingRows } from "@/components/products/product-draft";
import { ProductFields } from "@/components/products/product-fields";
import {
  hasErrors,
  isBelowCost,
  toProductForm,
  toUpdateRequest,
  validateProductForm,
  type ProductFormErrors,
  type ProductFormValues,
} from "@/components/products/product-form";
import { StockButton } from "@/components/stock/stock-button";
import { Button } from "@/components/ui/button";
import { FormError } from "@/components/ui/field";
import { useToast } from "@/components/ui/toast";
import { errorMessage, isConflict } from "@/lib/api";
import { getProduct, updateProduct } from "@/lib/products";
import type { ProductCategory, ProductDetail, Supplier } from "@/types/warehouse";

interface ProductInfoSectionProps {
  shopId: string;
  root: ProductDetail;
  categories: ProductCategory[];
  suppliers: Supplier[];
  onChanged: () => void;
}

export function ProductInfoSection({ shopId, root, categories, suppliers, onChanged }: ProductInfoSectionProps) {
  const { product } = root;
  const showToast = useToast();
  const [saved, setSaved] = useState(() => toProductForm(product, root.attributes));
  const [form, setForm] = useState(saved);
  const [errors, setErrors] = useState<ProductFormErrors>({});
  const [error, setError] = useState("");
  const [isUploading, setIsUploading] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isAskingBelowCost, setIsAskingBelowCost] = useState(false);

  const values: ProductFormValues = {
    ...form,
    attributeRows: keepExistingRows(form.attributeRows, root.attributes),
  };
  const isChanged = JSON.stringify(form) !== JSON.stringify(saved);

  async function save() {
    setError("");
    setIsAskingBelowCost(false);
    setIsSubmitting(true);
    try {
      const next = toProductForm(
        await updateProduct(shopId, product.id, toUpdateRequest(values, saved)),
        root.attributes,
      );
      setSaved(next);
      setForm(next);
      showToast("Đã lưu thông tin sản phẩm.");
      onChanged();
    } catch (cause) {
      setError(errorMessage(cause));
      if (isConflict(cause)) await reloadPrices();
    } finally {
      setIsSubmitting(false);
    }
  }

  /** Lấy giá mới nhất vào form, giữ nguyên các ô khác người dùng đang sửa dở. */
  async function reloadPrices() {
    try {
      const fresh = toProductForm((await getProduct(shopId, product.id)).product, root.attributes);
      if (fresh.salePrice === saved.salePrice && fresh.costPrice === saved.costPrice) return;
      setSaved(fresh);
      setForm((current) => ({ ...current, salePrice: fresh.salePrice, costPrice: fresh.costPrice }));
    } catch {
      // Không tải được thì giữ nguyên form, lần lưu sau máy chủ vẫn chặn nếu giá đã đổi
    }
  }

  function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextErrors = validateProductForm(values);
    setErrors(nextErrors);
    setError("");
    if (hasErrors(nextErrors) || isUploading) return;
    // Chỉ hỏi khi vừa đổi giá, không hỏi mỗi lần sửa tên một món đang xả hàng
    const isPriceChanged = values.salePrice !== saved.salePrice || values.costPrice !== saved.costPrice;
    if (isPriceChanged && isBelowCost(values)) setIsAskingBelowCost(true);
    else void save();
  }

  return (
    <DetailCard
      title="Thông tin chung"
      action={
        <div className="flex items-center gap-1 text-sm text-zinc-600">
          Tồn kho:
          <StockButton shopId={shopId} product={product} onChanged={onChanged} />
        </div>
      }
    >
      <form noValidate onSubmit={handleSubmit}>
        <fieldset disabled={isSubmitting} className="space-y-5 p-4">
          <ProductFields
            shopId={shopId}
            values={values}
            errors={errors}
            categories={categories}
            suppliers={suppliers}
            attributes={root.attributes}
            isCostHidden
            isUploading={isUploading}
            onUploadingChange={setIsUploading}
            onChange={(changes) => setForm((current) => ({ ...current, ...changes }))}
          />
          <FormError message={error} />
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
      {isAskingBelowCost && (
        <BelowCostDialog
          salePrice={Number(values.salePrice)}
          onConfirm={save}
          onClose={() => setIsAskingBelowCost(false)}
        />
      )}
    </DetailCard>
  );
}
