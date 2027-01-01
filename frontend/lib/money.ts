import { request } from "@/lib/api";
import type { MoneyField, MoneySlip, MoneyUpdateRequest } from "@/types/money";
import type { PagedResponse, TableFilterRequest } from "@/types/paging";

function url(shopId: string, path: string) {
  return `/money${path}?shop_id=${encodeURIComponent(shopId)}`;
}

export function searchMoneySlips(shopId: string, body: TableFilterRequest<MoneyField>, signal?: AbortSignal) {
  return request<PagedResponse<MoneySlip>>(url(shopId, "/search"), { method: "POST", body, signal });
}

export function adjustDebt(shopId: string, customerId: string, debt: number) {
  return request<MoneySlip>(url(shopId, "/adjust"), { method: "POST", body: { customer_id: customerId, debt } });
}

export function updateMoneySlip(shopId: string, id: string, body: MoneyUpdateRequest) {
  return request<MoneySlip>(url(shopId, `/${id}`), { method: "PATCH", body });
}

export function deleteMoneySlips(shopId: string, ids: string[]) {
  return request<boolean>(url(shopId, "/delete"), { method: "POST", body: { ids } });
}
