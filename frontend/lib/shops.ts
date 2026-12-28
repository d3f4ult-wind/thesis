/** Cửa hàng. Quản trị viên tạo cửa hàng và gán người, chủ sửa thông tin in trên hoá đơn. */
import type { PagedResponse, TableFilterRequest } from "@/types/paging";
import type { Shop, ShopAccount, ShopField, ShopInfoRequest, ShopSaveRequest } from "@/types/warehouse";
import { request } from "@/lib/api";
import { loadAllPages } from "@/lib/paging";

export function getShops(signal?: AbortSignal) {
  return loadAllPages((paging) => {
    const body: TableFilterRequest<ShopField> = { filters: [], sort: { name: "name", direction: "ASC" }, ...paging };
    return request<PagedResponse<Shop>>("/shop/search", { method: "POST", body, signal });
  });
}

export function searchAllShops(body: TableFilterRequest<ShopField>, signal?: AbortSignal) {
  return request<PagedResponse<Shop>>("/admin/shop/search", { method: "POST", body, signal });
}

export function createShop(body: ShopSaveRequest) {
  return request<Shop>("/admin/shop", { method: "POST", body });
}

export function updateShopAsAdmin(id: string, body: ShopSaveRequest) {
  return request<Shop>(`/admin/shop/${id}`, { method: "PATCH", body });
}

export function updateShop(id: string, body: ShopInfoRequest) {
  return request<Shop>(`/shop/${id}`, { method: "PATCH", body });
}

export function deleteShop(id: string) {
  return request<boolean>(`/admin/shop/${id}`, { method: "DELETE" });
}

export function getShopAccounts(shopId: string, signal?: AbortSignal) {
  return request<ShopAccount[]>(`/admin/shop/${shopId}/account`, { signal });
}
