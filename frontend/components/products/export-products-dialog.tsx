"use client";

import { useState } from "react";
import { UNCATEGORIZED } from "@/components/products/use-products";
import { Button } from "@/components/ui/button";
import { SelectField, TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { downloadProducts } from "@/lib/excel";
import type { FilterItem } from "@/types/paging";
import type { ProductCategory, ProductField } from "@/types/warehouse";

interface ExportProductsDialogProps {
  shopId: string;
  categories: ProductCategory[];
  onExported: () => void;
  onClose: () => void;
}

export function ExportProductsDialog({ shopId, categories, onExported, onClose }: ExportProductsDialogProps) {
  const showToast = useToast();
  const [keyword, setKeyword] = useState("");
  const [categoryId, setCategoryId] = useState("");
  const [fromDate, setFromDate] = useState("");
  const [toDate, setToDate] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const hasFilters = Boolean(keyword.trim() || categoryId || fromDate || toDate);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const filters: FilterItem<ProductField>[] = [];
    if (categoryId === UNCATEGORIZED) filters.push({ name: "product_category_id", type: "NULL" });
    else if (categoryId) filters.push({ name: "product_category_id", type: "EQUAL", value: categoryId });
    setIsSubmitting(true);
    try {
      await downloadProducts(shopId, {
        keyword: keyword.trim() || undefined,
        from_date: fromDate || undefined,
        to_date: toDate || undefined,
        filters,
        page_index: 1,
        page_size: 1,
      });
      onExported();
    } catch (cause) {
      showToast(errorMessage(cause), "error");
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title="Xuất sản phẩm ra Excel" isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <p className="text-sm text-zinc-600">Để trống tất cả để xuất toàn bộ sản phẩm của cửa hàng.</p>
          <TextField
            label="Tên hoặc mã sản phẩm"
            autoComplete="off"
            data-autofocus
            disabled={isSubmitting}
            value={keyword}
            onChange={(event) => setKeyword(event.target.value)}
          />
          <SelectField
            label="Danh mục"
            disabled={isSubmitting}
            value={categoryId}
            onChange={(event) => setCategoryId(event.target.value)}
          >
            <option value="">Tất cả danh mục</option>
            <option value={UNCATEGORIZED}>Chưa phân loại</option>
            {categories.map((category) => (
              <option key={category.id} value={category.id}>
                {category.name}
              </option>
            ))}
          </SelectField>
          <div className="grid gap-4 sm:grid-cols-2">
            <TextField
              label="Tạo từ ngày"
              type="date"
              disabled={isSubmitting}
              value={fromDate}
              max={toDate || undefined}
              onChange={(event) => setFromDate(event.target.value)}
              className="tabular-nums"
            />
            <TextField
              label="Đến ngày"
              type="date"
              disabled={isSubmitting}
              value={toDate}
              min={fromDate || undefined}
              onChange={(event) => setToDate(event.target.value)}
              className="tabular-nums"
            />
          </div>
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={isSubmitting}>
            {hasFilters ? "Xuất theo bộ lọc" : "Xuất tất cả"}
          </Button>
        </OverlayFooter>
      </form>
    </Overlay>
  );
}
