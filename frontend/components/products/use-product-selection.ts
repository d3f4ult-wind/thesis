"use client";

/**
 * Chọn nhiều sản phẩm để ngừng kinh doanh một lượt. Chọn sản phẩm gốc là chọn luôn các biến thể của nó.
 * Đổi trang, đổi bộ lọc thì bỏ chọn hết ("scope" khác đi), để không lỡ tay ngừng những món không còn nhìn thấy.
 */
import { useState } from "react";
import type { ProductRow } from "@/components/products/use-products";
import type { Product } from "@/types/warehouse";

export interface ProductSelection {
  products: Product[];
  isAllSelected: boolean;
  isSelected: (product: Product) => boolean;
  toggle: (product: Product) => void;
  toggleAll: () => void;
  clear: () => void;
}

export function useProductSelection(rows: ProductRow[], scope: string): ProductSelection {
  const [state, setState] = useState<{ scope: string; ids: string[] }>({ scope, ids: [] });
  const ids = new Set(state.scope === scope ? state.ids : []);
  const products = rows.flatMap(({ product, variants }) => {
    const selectedVariants = variants.filter((variant) => ids.has(variant.id));
    const isRootSelected = ids.has(product.id) && selectedVariants.length === variants.length;
    return isRootSelected ? [product, ...selectedVariants] : selectedVariants;
  });
  const selectedIds = products.map((product) => product.id);
  const allIds = rows.flatMap(({ product, variants }) => [product.id, ...variants.map((variant) => variant.id)]);
  const isAllSelected = allIds.length > 0 && selectedIds.length === allIds.length;

  function select(nextIds: string[]) {
    setState({ scope, ids: nextIds });
  }

  function toggle(product: Product) {
    const variants = rows.find((row) => row.product.id === product.id)?.variants ?? [];
    const familyIds = [product.id, ...variants.map((variant) => variant.id)];
    if (selectedIds.includes(product.id)) {
      select(selectedIds.filter((id) => !familyIds.includes(id) && id !== product.parent_id));
    } else {
      select([...new Set([...selectedIds, ...familyIds])]);
    }
  }

  return {
    products,
    isAllSelected,
    isSelected: (product) => selectedIds.includes(product.id),
    toggle,
    toggleAll: () => select(isAllSelected ? [] : allIds),
    clear: () => select([]),
  };
}
