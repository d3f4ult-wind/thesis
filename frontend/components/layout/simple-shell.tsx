"use client";

import { LayoutGrid, Warehouse } from "lucide-react";
import { cn } from "@/lib/utils";
import { AccountMenu } from "@/components/layout/account-menu";
import { HeaderLink } from "@/components/layout/app-shell";
import type { SwitchScope } from "@/types/warehouse";

interface SimpleShellProps {
  hasHomeLink?: boolean;
  isWide?: boolean;
  headerActions?: React.ReactNode;
  switchScope?: SwitchScope;
  children: React.ReactNode;
}

export function SimpleShell({
  hasHomeLink = false,
  isWide = false,
  headerActions,
  switchScope,
  children,
}: SimpleShellProps) {
  return (
    <div className="flex min-h-dvh flex-col">
      <header className="flex h-14 shrink-0 items-center gap-2 border-b border-zinc-200 bg-white px-3 sm:px-4">
        <Warehouse className="size-6 shrink-0 text-amber-700" strokeWidth={1.75} aria-hidden />
        <span className="font-semibold max-sm:hidden">Quản lý kho hàng</span>
        {hasHomeLink && <HeaderLink href="/" label="Chức năng" icon={LayoutGrid} />}
        {headerActions}
        <AccountMenu switchScope={switchScope} />
      </header>
      <main className={cn("mx-auto w-full flex-1 p-4", isWide ? "max-w-7xl sm:p-6" : "max-w-5xl sm:p-8")}>{children}</main>
    </div>
  );
}
