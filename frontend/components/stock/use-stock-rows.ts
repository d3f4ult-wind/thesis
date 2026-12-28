"use client";

/** Tải tồn kho thành cây: mỗi sản phẩm gốc kèm các biến thể của nó. */
import type { StockQuery } from "@/components/stock/use-stock-query";
import { loadAllPages } from "@/lib/paging";
import { PRODUCT_ACTIVE, searchStock } from "@/lib/stock";
import { useQuery } from "@/lib/use-query";
import type { PagedResponse } from "@/types/paging";
import type { StockItem } from "@/types/warehouse";

export interface StockRow {
  item: StockItem;
  variants: StockItem[];
}

async function loadRows(
  shopId: string,
  paging: StockQuery["paging"],
  isLowOnly: boolean,
  signal: AbortSignal,
): Promise<PagedResponse<StockRow>> {
  // Lọc hàng sắp hết thì hiện phẳng từng món, vì có thể chỉ một biến thể sắp hết chứ không phải cả nhóm
  if (isLowOnly) {
    const page = await searchStock(shopId, { filters: [], low_stock_only: true, ...paging }, signal);
    return { ...page, items: page.items.map((item) => ({ item, variants: [] })) };
  }
  const page = await searchStock(
    shopId,
    { filters: paging.keyword ? [PRODUCT_ACTIVE] : [PRODUCT_ACTIVE, { name: "parent_id", type: "NULL" }], ...paging },
    signal,
  );
  const rootIds = page.items.filter((item) => !item.parent_id).map((item) => item.product_id);
  const variants =
    rootIds.length === 0
      ? []
      : await loadAllPages((variantPaging) =>
          searchStock(
            shopId,
            {
              filters: [PRODUCT_ACTIVE, { name: "parent_id", type: "IN", values: rootIds }],
              sort: { name: "created_at", direction: "ASC" },
              ...variantPaging,
            },
            signal,
          ),
        );
  return {
    ...page,
    items: page.items
      .filter((item) => !item.parent_id || !rootIds.includes(item.parent_id))
      .map((item) => ({ item, variants: variants.filter((variant) => variant.parent_id === item.product_id) })),
  };
}

export function useStockRows(shopId: string, paging: StockQuery["paging"], isLowOnly: boolean) {
  return useQuery(`stock-tree:${shopId}:${isLowOnly}:${JSON.stringify(paging)}`, (signal) =>
    loadRows(shopId, paging, isLowOnly, signal),
  );
}
