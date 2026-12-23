import { request } from "@/lib/api";
import type { ActionHistory, HistoryField } from "@/types/history";
import type { PagedResponse, TableFilterRequest } from "@/types/paging";

export function searchHistory(shopId: string, body: TableFilterRequest<HistoryField>, signal?: AbortSignal) {
  return request<PagedResponse<ActionHistory>>(`/shop/${shopId}/history/search`, { method: "POST", body, signal });
}

export function deleteHistory(shopId: string, ids: string[]) {
  return request<boolean>(`/shop/${shopId}/history/delete`, { method: "POST", body: { ids } });
}
