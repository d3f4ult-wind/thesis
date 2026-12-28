/**
 * VAI TRÒ Ở CỬA HÀNG. role_code là chuỗi 0 và 1, mỗi vị trí là một vai trò: "11" là chủ, "01" là nhân viên.
 *
 * Giao diện chỉ dùng để ẨN HIỆN menu và nút cho gọn. Người chặn thật là máy chủ, nên có mở được trang bằng cách gõ địa chỉ
 * thì vẫn không lấy được số liệu.
 */
export const SHOP_ROLES = [
  { index: 0, label: "Chủ cửa hàng", description: "Làm được mọi việc, xem doanh thu, giá nhập, hủy đơn" },
  { index: 1, label: "Nhân viên", description: "Bán hàng, thu nợ, nhập hàng, xem kho" },
] as const;

export const ROLE_MANAGE = 0;
export const ROLE_SALE = 1;
export const DEFAULT_ROLE_CODE = "01";

/** Chủ làm được mọi việc của nhân viên, nên chủ luôn có cả hai số 1. */
export const MANAGER_ROLE_CODE = "11";

export function hasRole(roleCode: string | null, role: number): boolean {
  return roleCode?.[role] === "1";
}

export function isManagerCode(roleCode: string | null): boolean {
  return hasRole(roleCode, ROLE_MANAGE);
}

/** Có vai trò nào đó ở cửa hàng này không, chủ hay nhân viên đều được. */
export function canWork(roleCode: string | null): boolean {
  return hasRole(roleCode, ROLE_MANAGE) || hasRole(roleCode, ROLE_SALE);
}
