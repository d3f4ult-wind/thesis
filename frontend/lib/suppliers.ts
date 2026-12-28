/** Nhà phân phối. Chủ và nhân viên đều xem được, chỉ chủ thêm và sửa được. */
import { request } from "@/lib/api";
import type { Supplier, SupplierRequest } from "@/types/warehouse";

function url(shopId: string, path = "") {
  return `/supplier${path}?shop_id=${encodeURIComponent(shopId)}`;
}

export function getSuppliers(shopId: string, signal?: AbortSignal) {
  return request<Supplier[]>(url(shopId), { signal });
}

export function createSupplier(shopId: string, body: SupplierRequest) {
  return request<Supplier>(url(shopId), { method: "POST", body });
}

export function updateSupplier(shopId: string, id: string, body: SupplierRequest) {
  return request<Supplier>(url(shopId, `/${id}`), { method: "PUT", body });
}

/** Ngừng hoặc tiếp tục hợp tác. Không xoá, vì phiếu nhập cũ vẫn cần tên nhà phân phối này. */
export function updateSupplierActive(shopId: string, id: string, isActive: boolean) {
  return request<Supplier>(url(shopId, `/${id}/active`), { method: "PATCH", body: { is_active: isActive } });
}
