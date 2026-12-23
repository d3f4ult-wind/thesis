"use client";

import { ShoppingCart, Store, UserCog } from "lucide-react";
import { useSession } from "@/components/auth/use-session";
import { LinkCard } from "@/components/ui/link-card";
import { hasRole, ROLE_ADMIN, ROLE_MANAGE, ROLE_SALE } from "@/lib/roles";

const FUNCTIONS = [
  {
    role: ROLE_ADMIN,
    href: "/admin/accounts",
    icon: UserCog,
    title: "Quản lý hệ thống",
    description: "Tài khoản, phân quyền và cửa hàng",
  },
  {
    role: ROLE_MANAGE,
    href: "/shops",
    icon: Store,
    title: "Quản lý cửa hàng",
    description: "Sản phẩm, danh mục và cài đặt cửa hàng",
  },
  { role: ROLE_SALE, href: "/sales", icon: ShoppingCart, title: "Bán hàng", description: "Dành cho nhân viên bán hàng" },
];

export function FunctionPicker() {
  const { user } = useSession();
  return (
    <>
      <h1 className="mb-5 text-xl font-semibold">Chọn chức năng</h1>
      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
        {FUNCTIONS.filter(({ role }) => user && hasRole(user.roleCode, role)).map(({ role, ...card }) => (
          <LinkCard key={role} {...card} />
        ))}
      </div>
    </>
  );
}
