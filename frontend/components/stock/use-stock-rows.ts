"use client";

import type { StockQuery } from "@/components/stock/use-stock-query";
import { loadAllPages } from "@/lib/paging";
import { searchStock } from "@/lib/stock";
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
  signal: AbortSignal,
): Promise<PagedResponse<StockRow>> {
  const page = await searchStock(
    shopId,
    { filters: paging.keyword ? [] : [{ name: "parent_id", type: "NULL" }], ...paging },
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
              filters: [{ name: "parent_id", type: "IN", values: rootIds }],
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

export function useStockRows(shopId: string, paging: StockQuery["paging"]) {
  return useQuery(`stock-tree:${shopId}:${JSON.stringify(paging)}`, (signal) => loadRows(shopId, paging, signal));
}
