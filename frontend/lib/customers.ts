import { request } from "@/lib/api";
import type { Customer, CustomerDetail, CustomerField, CustomerRequest } from "@/types/customer";
import type { PagedResponse, TableFilterRequest } from "@/types/paging";

function url(shopId: string, path = "") {
  return `/customer${path}?shop_id=${encodeURIComponent(shopId)}`;
}

export function searchCustomers(shopId: string, body: TableFilterRequest<CustomerField>, signal?: AbortSignal) {
  return request<PagedResponse<Customer>>(url(shopId, "/search"), { method: "POST", body, signal });
}

export function getCustomer(shopId: string, id: string, signal?: AbortSignal) {
  return request<CustomerDetail>(url(shopId, `/${id}`), { signal });
}

export function createCustomer(shopId: string, body: CustomerRequest) {
  return request<Customer>(url(shopId), { method: "POST", body });
}

export function updateCustomer(shopId: string, id: string, body: CustomerRequest) {
  return request<Customer>(url(shopId, `/${id}`), { method: "PUT", body });
}

export function deleteCustomers(shopId: string, ids: string[]) {
  return request<boolean>(url(shopId, "/delete"), { method: "POST", body: { ids } });
}
