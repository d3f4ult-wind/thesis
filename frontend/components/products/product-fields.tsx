"use client";

/** Các ô nhập của một sản phẩm hoặc một biến thể. Form thêm mới, form sửa và cửa sổ biến thể dùng chung. */
import { useId, useState } from "react";
import { Eye, EyeOff, ImagePlus, LoaderCircle, X } from "lucide-react";
import { AttributeRows } from "@/components/products/attribute-rows";
import type { ProductFormErrors, ProductFormValues } from "@/components/products/product-form";
import { ProductImage } from "@/components/products/product-image";
import { QuantityField } from "@/components/stock/quantity-field";
import { Button } from "@/components/ui/button";
import { SelectField, TextAreaField, TextField } from "@/components/ui/field";
import { MoneyField } from "@/components/ui/money-field";
import { errorMessage } from "@/lib/api";
import { uploadProductImage } from "@/lib/products";
import { cn } from "@/lib/utils";
import type { ProductAttribute, ProductCategory, Supplier } from "@/types/warehouse";

/** Ảnh gốc, trước khi thu nhỏ. Ảnh chụp điện thoại thường 3 đến 12 MB, nặng hơn mức này thì gần như chắc chắn chọn nhầm file. */
const MAX_IMAGE_SIZE = 30 * 1024 * 1024;

/** Gợi ý đơn vị hay dùng ở quán, vẫn gõ được đơn vị khác. */
const UNIT_SUGGESTIONS = ["cái", "bộ", "chiếc", "mét", "m²", "hộp", "thùng", "cuộn", "viên", "kg", "công"];

interface CostFieldProps {
  value: string;
  error?: string;
  /** Sửa sản phẩm thì che sẵn, vì có thể khách đang đứng cạnh. Thêm mới thì hiện để gõ. */
  isHidden: boolean;
  onChange: (value: string) => void;
}

function CostField({ value, error, isHidden, onChange }: CostFieldProps) {
  const [isShown, setIsShown] = useState(!isHidden);
  const [isFocused, setIsFocused] = useState(false);
  const Icon = isShown ? EyeOff : Eye;
  return (
    <MoneyField
      label="Giá nhập (đ)"
      value={value}
      error={error}
      // Bấm vào ô để gõ thì tạm hiện, rời ô thì che lại
      isMasked={!isShown && !isFocused && value !== ""}
      onFocus={() => setIsFocused(true)}
      onBlur={() => setIsFocused(false)}
      onChange={onChange}
      action={
        isHidden && (
          <Button
            variant="ghost"
            className="h-6 gap-1 px-1.5 text-xs"
            aria-pressed={isShown}
            onClick={() => setIsShown((current) => !current)}
          >
            <Icon className="size-3.5" strokeWidth={1.75} aria-hidden />
            {isShown ? "Che" : "Hiện"}
          </Button>
        )
      }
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
      setError("Ảnh không được vượt quá 30MB.");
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
          <p className="text-sm text-zinc-600">JPG, PNG hoặc WEBP. Ảnh nặng sẽ tự thu nhỏ.</p>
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
  return (
    <div className="space-y-4 rounded-lg border border-zinc-200 p-4">
      <CheckField
        label="Theo dõi tồn kho"
        description="Bán thì trừ kho, nhập thì cộng. Bỏ chọn cho thứ không đếm được, ví dụ công lắp đặt."
        checked={values.hasStock}
        onChange={(hasStock) => onChange({ hasStock })}
      />
      {values.hasStock && (
        <div className={cn("grid gap-4", hasInitialStock && "grid-cols-2")}>
          {hasInitialStock && (
            <QuantityField
              label="Tồn ban đầu"
              placeholder="0"
              value={values.stock}
              error={errors.stock}
              onChange={(stock) => onChange({ stock })}
            />
          )}
          <div className="space-y-1.5">
            <QuantityField
              label="Ngưỡng sắp hết"
              placeholder="0"
              value={values.minStock}
              error={errors.minStock}
              onChange={(minStock) => onChange({ minStock })}
            />
            <p className="text-xs text-zinc-600">Còn từ mức này trở xuống thì nhắc nhập hàng.</p>
          </div>
        </div>
      )}
    </div>
  );
}

interface ProductFieldsProps {
  shopId: string;
  values: ProductFormValues;
  errors: ProductFormErrors;
  categories?: ProductCategory[];
  suppliers?: Supplier[];
  attributes?: ProductAttribute[];
  isVariant?: boolean;
  hasInitialStock?: boolean;
  isCostHidden?: boolean;
  isUploading: boolean;
  onUploadingChange: (isUploading: boolean) => void;
  onChange: (values: Partial<ProductFormValues>) => void;
}

export function ProductFields({
  shopId,
  values,
  errors,
  categories = [],
  suppliers = [],
  attributes = [],
  isVariant = false,
  hasInitialStock = false,
  isCostHidden = false,
  isUploading,
  onUploadingChange,
  onChange,
}: ProductFieldsProps) {
  const unitListId = useId();
  // Nhà phân phối đã ngừng thì không cho chọn nữa, trừ khi sản phẩm này đang ghi đúng nhà đó
  const supplierOptions = suppliers.filter((supplier) => supplier.is_active || supplier.id === values.supplierId);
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
          placeholder="Để trống để tự cấp mã"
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
          label="Giá bán (đ)"
          value={values.salePrice}
          error={errors.salePrice}
          onChange={(salePrice) => onChange({ salePrice })}
        />
        <CostField
          value={values.costPrice}
          error={errors.costPrice}
          isHidden={isCostHidden}
          onChange={(costPrice) => onChange({ costPrice })}
        />
      </div>
      <div className="grid grid-cols-2 gap-4">
        <TextField
          label="Đơn vị tính"
          list={unitListId}
          autoComplete="off"
          placeholder="cái"
          value={values.unitName}
          error={errors.unitName}
          onChange={(event) => onChange({ unitName: event.target.value })}
        />
        <datalist id={unitListId}>
          {UNIT_SUGGESTIONS.map((unit) => (
            <option key={unit} value={unit} />
          ))}
        </datalist>
        <SelectField
          label="Nhà phân phối"
          value={values.supplierId}
          onChange={(event) => onChange({ supplierId: event.target.value })}
        >
          <option value="">Không ghi</option>
          {supplierOptions.map((supplier) => (
            <option key={supplier.id} value={supplier.id}>
              {supplier.name}
              {!supplier.is_active && " (đã ngừng)"}
            </option>
          ))}
        </SelectField>
      </div>
      <StockFields values={values} errors={errors} hasInitialStock={hasInitialStock} onChange={onChange} />
      {!isVariant && (
        <TextAreaField
          label="Mô tả"
          rows={3}
          maxLength={2000}
          value={values.description}
          onChange={(event) => onChange({ description: event.target.value })}
        />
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
