"use client";

import { useState } from "react";
import { ImagePlus, LoaderCircle, X } from "lucide-react";
import { AttributeRows } from "@/components/products/attribute-rows";
import type { ProductFormErrors, ProductFormValues } from "@/components/products/product-form";
import { ProductImage } from "@/components/products/product-image";
import { QuantityField } from "@/components/stock/quantity-field";
import { Button } from "@/components/ui/button";
import { SelectField, TextAreaField, TextField } from "@/components/ui/field";
import { errorMessage } from "@/lib/api";
import { uploadProductImage } from "@/lib/products";
import { cn, formatNumber } from "@/lib/utils";
import type { ProductAttribute, ProductCategory, ProductUnit } from "@/types/warehouse";

const MAX_PRICE_LENGTH = 15;
const MAX_IMAGE_SIZE = 5 * 1024 * 1024;

interface MoneyFieldProps {
  label: string;
  value: string;
  error?: string;
  onChange: (value: string) => void;
}

function MoneyField({ label, value, error, onChange }: MoneyFieldProps) {
  const [isFocused, setIsFocused] = useState(false);
  return (
    <TextField
      label={`${label} (₫)`}
      inputMode="numeric"
      autoComplete="off"
      value={isFocused || !value ? value : formatNumber(Number(value))}
      error={error}
      onFocus={() => setIsFocused(true)}
      onBlur={() => setIsFocused(false)}
      onChange={(event) => onChange(event.target.value.replace(/\D/g, "").slice(0, MAX_PRICE_LENGTH))}
      className="text-right tabular-nums"
    />
  );
}

interface ImageFieldProps {
  shopId: string;
  value: string | null;
  isUploading: boolean;
  onUploadingChange: (isUploading: boolean) => void;
  onChange: (imageUrl: string | null) => void;
}

function ImageField({ shopId, value, isUploading, onUploadingChange, onChange }: ImageFieldProps) {
  const [error, setError] = useState("");
  const Icon = isUploading ? LoaderCircle : ImagePlus;

  async function handleSelect(event: React.ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0];
    event.target.value = "";
    if (!file) return;
    if (file.size > MAX_IMAGE_SIZE) {
      setError("Ảnh không được vượt quá 5MB.");
      return;
    }
    setError("");
    onUploadingChange(true);
    try {
      onChange((await uploadProductImage(shopId, file)).image_url);
    } catch (cause) {
      setError(errorMessage(cause));
    } finally {
      onUploadingChange(false);
    }
  }

  return (
    <div className="flex items-center gap-4">
      <ProductImage imageUrl={value} className="size-20" />
      <div className="space-y-1.5">
        <div className="flex flex-wrap gap-2">
          <label className="inline-flex h-10 cursor-pointer items-center gap-2 rounded-lg border border-zinc-200 bg-white px-4 text-sm font-medium hover:border-zinc-300 hover:bg-zinc-50 has-focus-visible:ring-2 has-focus-visible:ring-yellow-500 has-disabled:cursor-not-allowed has-disabled:opacity-50">
            <Icon className={isUploading ? "size-4 animate-spin" : "size-4"} strokeWidth={1.75} aria-hidden />
            {value ? "Đổi ảnh" : "Thêm ảnh"}
            <input
              type="file"
              accept="image/jpeg,image/png,image/webp"
              disabled={isUploading}
              onChange={handleSelect}
              className="sr-only"
            />
          </label>
          {value && (
            <Button variant="ghost" className="px-3" disabled={isUploading} onClick={() => onChange(null)}>
              <X className="size-4" strokeWidth={1.75} aria-hidden />
              Bỏ ảnh
            </Button>
          )}
        </div>
        {error ? (
          <p role="alert" className="text-sm text-rose-700">
            {error}
          </p>
        ) : (
          <p className="text-sm text-zinc-600">JPG, PNG hoặc WEBP, tối đa 5MB</p>
        )}
      </div>
    </div>
  );
}

interface CheckFieldProps {
  label: string;
  description: string;
  checked: boolean;
  onChange: (checked: boolean) => void;
}

function CheckField({ label, description, checked, onChange }: CheckFieldProps) {
  return (
    <label className="flex cursor-pointer items-start gap-3 text-sm">
      <input
        type="checkbox"
        checked={checked}
        onChange={(event) => onChange(event.target.checked)}
        className="mt-0.5 size-4 shrink-0 accent-yellow-500 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-yellow-500"
      />
      <span>
        <span className="block font-medium">{label}</span>
        <span className="text-zinc-600">{description}</span>
      </span>
    </label>
  );
}

interface StockFieldsProps {
  values: ProductFormValues;
  errors: ProductFormErrors;
  hasInitialStock: boolean;
  onChange: (values: Partial<ProductFormValues>) => void;
}

function StockFields({ values, errors, hasInitialStock, onChange }: StockFieldsProps) {
  const isOpen = values.hasStock || Boolean(errors.minStock || errors.maxStock);
  return (
    <div className="space-y-4 rounded-lg border border-zinc-200 p-4">
      <CheckField
        label="Quản lý tồn kho"
        description="Cho phép nhập, xuất và theo dõi số lượng."
        checked={values.hasStock}
        onChange={(hasStock) => onChange({ hasStock })}
      />
      {isOpen && (
        <>
          {hasInitialStock && (
            <QuantityField
              label="Tồn ban đầu"
              placeholder="0"
              value={values.stock}
              error={errors.stock}
              onChange={(stock) => onChange({ stock })}
            />
          )}
          <div className="grid grid-cols-2 gap-4">
            <QuantityField
              label="Tồn tối thiểu"
              placeholder="Không giới hạn"
              value={values.minStock}
              error={errors.minStock}
              onChange={(minStock) => onChange({ minStock })}
            />
            <QuantityField
              label="Tồn tối đa"
              placeholder="Không giới hạn"
              value={values.maxStock}
              error={errors.maxStock}
              onChange={(maxStock) => onChange({ maxStock })}
            />
          </div>
          <CheckField
            label="Chặn khi vượt mức tồn"
            description="Không cho nhập quá mức tối đa hoặc xuất dưới mức tối thiểu."
            checked={values.validateStock}
            onChange={(validateStock) => onChange({ validateStock })}
          />
        </>
      )}
    </div>
  );
}

interface ProductFieldsProps {
  shopId: string;
  values: ProductFormValues;
  errors: ProductFormErrors;
  categories?: ProductCategory[];
  attributes?: ProductAttribute[];
  units?: ProductUnit[];
  isVariant?: boolean;
  hasInitialStock?: boolean;
  isUploading: boolean;
  onUploadingChange: (isUploading: boolean) => void;
  onChange: (values: Partial<ProductFormValues>) => void;
}

export function ProductFields({
  shopId,
  values,
  errors,
  categories = [],
  attributes = [],
  units = [],
  isVariant = false,
  hasInitialStock = false,
  isUploading,
  onUploadingChange,
  onChange,
}: ProductFieldsProps) {
  return (
    <>
      <ImageField
        shopId={shopId}
        value={values.imageUrl}
        isUploading={isUploading}
        onUploadingChange={onUploadingChange}
        onChange={(imageUrl) => onChange({ imageUrl })}
      />
      <TextField
        label={isVariant ? "Tên biến thể" : "Tên sản phẩm"}
        value={values.name}
        error={errors.name}
        onChange={(event) => onChange({ name: event.target.value })}
      />
      <div className={cn("grid gap-4", !isVariant && "sm:grid-cols-2")}>
        <TextField
          label={isVariant ? "Mã biến thể" : "Mã sản phẩm"}
          placeholder="Để trống để tự sinh"
          autoComplete="off"
          value={values.code}
          error={errors.code}
          onChange={(event) => onChange({ code: event.target.value })}
          className="font-mono tabular-nums"
        />
        {!isVariant && (
          <SelectField
            label="Danh mục"
            value={values.categoryId}
            onChange={(event) => onChange({ categoryId: event.target.value })}
          >
            <option value="">Chưa phân loại</option>
            {categories.map((category) => (
              <option key={category.id} value={category.id}>
                {category.name}
              </option>
            ))}
          </SelectField>
        )}
      </div>
      <div className="grid grid-cols-2 gap-4">
        <MoneyField
          label="Giá bán"
          value={values.salePrice}
          error={errors.salePrice}
          onChange={(salePrice) => onChange({ salePrice })}
        />
        <MoneyField
          label="Giá vốn"
          value={values.costPrice}
          error={errors.costPrice}
          onChange={(costPrice) => onChange({ costPrice })}
        />
      </div>
      <StockFields values={values} errors={errors} hasInitialStock={hasInitialStock} onChange={onChange} />
      {!isVariant && (
        <TextAreaField
          label="Mô tả"
          rows={3}
          value={values.description}
          onChange={(event) => onChange({ description: event.target.value })}
        />
      )}
      {units.length > 0 && (
        <SelectField
          label="Đơn vị tính"
          value={values.unitId}
          onChange={(event) => onChange({ unitId: event.target.value })}
        >
          <option value="">Không chọn</option>
          {units.map((unit) => (
            <option key={unit.id} value={unit.id}>
              {unit.name}
            </option>
          ))}
        </SelectField>
      )}
      {attributes.length > 0 && (
        <AttributeRows
          attributes={attributes}
          rows={values.attributeRows}
          error={errors.attributeRows}
          onChange={(attributeRows) => onChange({ attributeRows })}
        />
      )}
    </>
  );
}
