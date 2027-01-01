import type { PagedResponse, TableFilterRequest } from "@/types/paging";
import type {
  Shop,
  ShopAccount,
  ShopAi,
  ShopAiRequest,
  ShopField,
  ShopInfoRequest,
  ShopSaveRequest,
  SwitchAccount,
} from "@/types/warehouse";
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

export function getShopAi(id: string, signal?: AbortSignal) {
  return request<ShopAi>(`/shop/${id}/ai`, { signal });
}

export function updateShopAi(id: string, body: ShopAiRequest) {
  return request<boolean>(`/shop/${id}/ai`, { method: "PUT", body });
}

export function deleteShop(id: string) {
  return request<boolean>(`/admin/shop/${id}`, { method: "DELETE" });
}

export function getSwitchAccounts(shopId: string, signal?: AbortSignal) {
  return request<SwitchAccount[]>(`/shop/${shopId}/switch-account`, { signal });
}

export function getShopAccounts(shopId: string, signal?: AbortSignal) {
  return request<ShopAccount[]>(`/admin/shop/${shopId}/account`, { signal });
}
