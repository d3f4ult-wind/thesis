import type { PagedResponse, TableFilterRequest } from "@/types/paging";
import type { AdminShopField, Shop, ShopCreateRequest, ShopField } from "@/types/warehouse";
import { request } from "@/lib/api";
import { loadAllPages } from "@/lib/paging";

export function getShops(signal?: AbortSignal) {
  return loadAllPages((paging) => {
    const body: TableFilterRequest<ShopField> = { filters: [], sort: { name: "name", direction: "ASC" }, ...paging };
    return request<PagedResponse<Shop>>("/shop/search", { method: "POST", body, signal });
  });
}

export function searchAllShops(body: TableFilterRequest<AdminShopField>, signal?: AbortSignal) {
  return request<PagedResponse<Shop>>("/admin/shop/search", { method: "POST", body, signal });
}

export function createShop(body: ShopCreateRequest) {
  return request<Shop>("/admin/shop", { method: "POST", body });
}

export function updateShop(id: string, name: string) {
  return request<Shop>(`/shop/${id}`, { method: "PATCH", body: { name } });
}
