"use client";

import { Store, UserCog, UsersRound } from "lucide-react";
import { AppShell } from "@/components/layout/app-shell";

const NAV_ITEMS = [
  { href: "/admin/accounts", label: "Tài khoản", icon: UsersRound },
  { href: "/admin/shops", label: "Cửa hàng", icon: Store },
];

export function AdminShell({ children }: { children: React.ReactNode }) {
  return (
    <AppShell title="Quản lý hệ thống" icon={UserCog} items={NAV_ITEMS}>
      {children}
    </AppShell>
  );
}
