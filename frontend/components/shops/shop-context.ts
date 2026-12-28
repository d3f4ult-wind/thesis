"use client";

/**
 * CỬA HÀNG ĐANG MỞ. Mọi trang nằm trong ShopShell gọi useShop() là biết đang ở cửa hàng nào và mình có phải chủ không,
 * khỏi phải truyền qua từng lớp.
 */
import { createContext, useContext, type Dispatch, type SetStateAction } from "react";
import type { ProductQuery } from "@/components/products/use-products";
import type { Shop } from "@/types/warehouse";

export interface ShopContextValue {
  shop: Shop;
  /** true nếu người đang đăng nhập là chủ. Dùng để ẩn hiện nút, còn chặn thật là ở máy chủ. */
  isManager: boolean;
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
