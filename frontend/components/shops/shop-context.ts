"use client";

import { createContext, useContext, type Dispatch, type SetStateAction } from "react";
import type { ProductQuery } from "@/components/products/use-products";
import type { Shop } from "@/types/warehouse";

export interface ShopContextValue {
  shop: Shop;
  reloadShop: () => void;
  productQuery: ProductQuery;
  setProductQuery: Dispatch<SetStateAction<ProductQuery>>;
}

export const ShopContext = createContext<ShopContextValue | null>(null);

export function useShop(): ShopContextValue {
  const value = useContext(ShopContext);
  if (!value) throw new Error("useShop phải được dùng bên trong ShopShell");
  return value;
}
