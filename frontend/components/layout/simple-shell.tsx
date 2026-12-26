"use client";

import { LayoutGrid, Warehouse } from "lucide-react";
import { AccountMenu } from "@/components/layout/account-menu";
import { HeaderLink } from "@/components/layout/app-shell";

interface SimpleShellProps {
  hasHomeLink?: boolean;
  headerActions?: React.ReactNode;
  children: React.ReactNode;
}

export function SimpleShell({ hasHomeLink = false, headerActions, children }: SimpleShellProps) {
  return (
    <div className="flex min-h-dvh flex-col">
      <header className="flex h-14 shrink-0 items-center gap-2 border-b border-zinc-200 bg-white px-3 sm:px-4">
        <Warehouse className="size-6 shrink-0 text-amber-700" strokeWidth={1.75} aria-hidden />
        <span className="font-semibold max-sm:hidden">Quản lý kho hàng</span>
        {hasHomeLink && <HeaderLink href="/" label="Chức năng" icon={LayoutGrid} />}
        {headerActions}
        <AccountMenu />
      </header>
      <main className="mx-auto w-full max-w-5xl flex-1 p-4 sm:p-8">{children}</main>
    </div>
  );
}
