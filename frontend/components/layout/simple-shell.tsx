"use client";

/** Khung trang đơn giản, không có menu bên trái. Dùng cho trang chọn cửa hàng. */
import { Warehouse } from "lucide-react";
import { AccountMenu } from "@/components/layout/account-menu";

export function SimpleShell({ children }: { children: React.ReactNode }) {
  return (
    <div className="flex min-h-dvh flex-col">
      <header className="flex h-14 shrink-0 items-center gap-2 border-b border-zinc-200 bg-white px-3 sm:px-4">
        <Warehouse className="size-6 shrink-0 text-amber-700" strokeWidth={1.75} aria-hidden />
        <span className="font-semibold max-sm:hidden">Quản lý bán hàng</span>
        <AccountMenu />
      </header>
      <main className="mx-auto w-full max-w-5xl flex-1 p-4 sm:p-8">{children}</main>
    </div>
  );
}
