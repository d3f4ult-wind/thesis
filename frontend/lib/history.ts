/** Đọc nhật ký thao tác và nhật ký lỗi. Nhật ký chỉ xem, không có hàm xoá. */
import { request } from "@/lib/api";
import type { ActionHistory, ErrorLog, ErrorLogField, HistoryField } from "@/types/history";
import type { PagedResponse, TableFilterRequest } from "@/types/paging";

/** Nhật ký của một cửa hàng, chỉ chủ xem được. */
export function searchHistory(shopId: string, body: TableFilterRequest<HistoryField>, signal?: AbortSignal) {
  return request<PagedResponse<ActionHistory>>(`/shop/${shopId}/history/search`, { method: "POST", body, signal });
}

/** Nhật ký về tài khoản và cửa hàng, cho quản trị viên. Không có tiền và kho. */
export function searchAdminHistory(body: TableFilterRequest<HistoryField>, signal?: AbortSignal) {
  return request<PagedResponse<ActionHistory>>("/admin/history/search", { method: "POST", body, signal });
}

export function searchErrorLogs(body: TableFilterRequest<ErrorLogField>, signal?: AbortSignal) {
  return request<PagedResponse<ErrorLog>>("/admin/error-log/search", { method: "POST", body, signal });
}

export function updateErrorLog(id: string, isResolved: boolean) {
  return request<ErrorLog>(`/admin/error-log/${id}/resolved`, { method: "PATCH", body: { is_resolved: isResolved } });
}
