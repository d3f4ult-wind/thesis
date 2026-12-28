"use client";

/** Khung trang của quản trị viên. Quản trị viên chỉ lo tài khoản và máy móc, không vào được cửa hàng để xem doanh thu. */
import { Bug, History, Store, UserCog, UsersRound } from "lucide-react";
import { AppShell } from "@/components/layout/app-shell";

const NAV_ITEMS = [
  { href: "/admin/accounts", label: "Tài khoản", icon: UsersRound },
  { href: "/admin/shops", label: "Cửa hàng", icon: Store },
  { href: "/admin/history", label: "Nhật ký tài khoản", icon: History },
  { href: "/admin/errors", label: "Lỗi hệ thống", icon: Bug },
];

export function AdminShell({ children }: { children: React.ReactNode }) {
  return (
    <AppShell title="Quản lý hệ thống" icon={UserCog} items={NAV_ITEMS}>
      {children}
    </AppShell>
  );
}
