export const ROLES = [
  { index: 0, label: "Quản trị viên", description: "Quản lý tài khoản và phân quyền" },
  { index: 1, label: "Quản lý", description: "Vai trò quản lý cửa hàng, kho" },
  { index: 2, label: "Bán hàng", description: "Vai trò nhân viên bán hàng" },
] as const;

export const ROLE_ADMIN = 0;
export const ROLE_MANAGE = 1;
export const ROLE_SALE = 2;

export function hasRole(roleCode: string, role: number): boolean {
  return roleCode[role] === "1";
}

export function getRoles(roleCode: string): number[] {
  return ROLES.map((role) => role.index).filter((index) => hasRole(roleCode, index));
}

export function toRoleCode(roles: number[]): string {
  return ROLES.map((role) => (roles.includes(role.index) ? "1" : "0")).join("");
}

export function roleCodesWith(role: number): string[] {
  const codes: string[] = [];
  for (let length = role + 1; length <= ROLES.length; length++) {
    for (let value = 0; value < 2 ** length; value++) {
      const code = value.toString(2).padStart(length, "0");
      if (hasRole(code, role)) codes.push(code);
    }
  }
  return codes;
}
