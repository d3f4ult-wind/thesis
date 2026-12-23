export const SHOP_ROLES = [
  { index: 0, label: "Quản lý" },
  { index: 1, label: "Bán hàng" },
] as const;

export const ROLE_MANAGE = 0;
export const ROLE_SALE = 1;
export const DEFAULT_ROLE_CODE = "01";

export function hasRole(roleCode: string | null, role: number): boolean {
  return roleCode?.[role] === "1";
}

export function toggleRole(roleCode: string, role: number): string {
  return SHOP_ROLES.map(({ index }) => (hasRole(roleCode, index) !== (index === role) ? "1" : "0")).join("");
}
