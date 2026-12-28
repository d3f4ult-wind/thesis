"use client";

/** Tải danh sách sản phẩm thành cây: mỗi sản phẩm gốc kèm các biến thể của nó. */
import { getVariants, searchProducts } from "@/lib/products";
import { useQuery } from "@/lib/use-query";
import type { FilterItem, SortItem, TableFilterRequest } from "@/types/paging";
import type { Product, ProductField } from "@/types/warehouse";

export const UNCATEGORIZED = "none";

/** Lọc theo tình trạng kinh doanh. Mặc định chỉ hiện món đang bán. */
export type ProductStatus = "active" | "inactive" | "all";

export interface ProductQuery {
  keyword: string;
  categoryId: string;
  status: ProductStatus;
  sort: SortItem<ProductField>;
  pageIndex: number;
  pageSize: number;
}

export const INITIAL_PRODUCT_QUERY: ProductQuery = {
  keyword: "",
  categoryId: "",
  status: "active",
  sort: { name: "created_at", direction: "DESC" },
  pageIndex: 1,
  pageSize: 20,
};

export interface ProductRow {
  product: Product;
  variants: Product[];
}

function toStatusFilters(status: ProductStatus): FilterItem<ProductField>[] {
  return status === "all" ? [] : [{ name: "is_active", type: "EQUAL", value: String(status === "active") }];
}

function toRequest(query: ProductQuery): TableFilterRequest<ProductField> {
  const filters = toStatusFilters(query.status);
  // Đang tìm, hoặc đang xem hàng đã ngừng, thì hiện phẳng từng món: có thể chỉ một biến thể đã ngừng, gốc vẫn đang bán
  if (!query.keyword && query.status !== "inactive") filters.push({ name: "parent_id", type: "NULL" });
  if (query.categoryId === UNCATEGORIZED) filters.push({ name: "product_category_id", type: "NULL" });
  else if (query.categoryId) filters.push({ name: "product_category_id", type: "EQUAL", value: query.categoryId });
  return {
    keyword: query.keyword || undefined,
    filters,
    sort: query.sort,
    page_index: query.pageIndex,
    page_size: query.pageSize,
  };
}

async function loadRows(
  shopId: string,
  body: TableFilterRequest<ProductField>,
  status: ProductStatus,
  signal: AbortSignal,
) {
  const page = await searchProducts(shopId, body, signal);
  const rootIds = page.items.filter((product) => !product.parent_id).map((product) => product.id);
  const variants = await getVariants(shopId, rootIds, toStatusFilters(status), signal);
  const rows: ProductRow[] = page.items
    .filter((product) => !product.parent_id || !rootIds.includes(product.parent_id))
    .map((product) => ({ product, variants: variants.filter((variant) => variant.parent_id === product.id) }));
  return { rows, totalItems: page.total_items };
}

export function useProducts(shopId: string, query: ProductQuery) {
  const body = toRequest(query);
  return useQuery(`${shopId}:${JSON.stringify(body)}`, (signal) => loadRows(shopId, body, query.status, signal));
}
