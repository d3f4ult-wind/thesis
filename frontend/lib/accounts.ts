import type { Account, AccountCreateRequest, AccountField } from "@/types/account";
import type { PagedResponse, TableFilterRequest } from "@/types/paging";
import { request } from "@/lib/api";

export function searchAccounts(body: TableFilterRequest<AccountField>, signal?: AbortSignal) {
  return request<PagedResponse<Account>>("/admin/account/search", { method: "POST", body, signal });
}

export function getAccount(id: string, signal?: AbortSignal) {
  return request<Account>(`/account/${id}`, { signal });
}

export function createAccount(body: AccountCreateRequest) {
  return request<Account>("/admin/account", { method: "POST", body });
}

export function updateAccountActive(id: string, isActive: boolean) {
  return request<boolean>(`/admin/account/${id}/active`, {
    method: "PATCH",
    body: { is_active: isActive },
  });
}

export function updateAccountRole(id: string, roleCode: string) {
  return request<boolean>(`/admin/account/${id}/role`, {
    method: "PATCH",
    body: { role_code: roleCode },
  });
}

export function deleteAccount(id: string) {
  return request<boolean>(`/admin/account/${id}`, { method: "DELETE" });
}
