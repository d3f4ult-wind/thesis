"use client";

import { useState } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { KeyRound, LogOut, Menu, PanelLeftClose, PanelLeftOpen, UsersRound, Warehouse } from "lucide-react";
import { ChangePasswordDialog } from "@/components/auth/change-password-dialog";
import { useLogout } from "@/components/auth/use-logout";
import { useSession } from "@/components/auth/use-session";
import { Button } from "@/components/ui/button";
import { Overlay } from "@/components/ui/overlay";
import { cn } from "@/lib/utils";

const NAV_ITEMS = [{ href: "/admin/accounts", label: "Tài khoản", icon: UsersRound }];

function Navigation({ isCollapsed = false, onNavigate }: { isCollapsed?: boolean; onNavigate?: () => void }) {
  const pathname = usePathname();
  return (
    <nav aria-label="Menu chính" className="space-y-1 p-2">
      {NAV_ITEMS.map(({ href, label, icon: Icon }) => {
        const isActive = pathname.startsWith(href);
        return (
          <Link
            key={href}
            href={href}
            onClick={onNavigate}
            aria-current={isActive ? "page" : undefined}
            aria-label={label}
            title={isCollapsed ? label : undefined}
            className={cn(
              "flex h-10 items-center gap-3 rounded-lg px-3 text-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500",
              isCollapsed && "justify-center",
              isActive ? "bg-yellow-100/70 font-medium text-yellow-800" : "text-zinc-600 hover:bg-zinc-100",
            )}
          >
            <Icon className="size-5 shrink-0" strokeWidth={1.75} aria-hidden />
            {!isCollapsed && label}
          </Link>
        );
      })}
    </nav>
  );
}

export function AdminShell({ children }: { children: React.ReactNode }) {
  const { user } = useSession();
  const { isLoggingOut, handleLogout } = useLogout();
  const [isCollapsed, setIsCollapsed] = useState(false);
  const [isMenuOpen, setIsMenuOpen] = useState(false);
  const [isChangingPassword, setIsChangingPassword] = useState(false);
  const CollapseIcon = isCollapsed ? PanelLeftOpen : PanelLeftClose;

  return (
    <div className="flex h-dvh">
      <aside
        className={cn(
          "hidden shrink-0 flex-col border-r border-zinc-200 bg-white lg:flex",
          isCollapsed ? "w-16" : "w-60",
        )}
      >
        <div className={cn("flex h-14 items-center gap-2.5 border-b border-zinc-200 px-4", isCollapsed && "justify-center")}>
          <Warehouse className="size-6 shrink-0 text-amber-700" strokeWidth={1.75} aria-hidden />
          {!isCollapsed && <span className="font-semibold">Quản lý kho hàng</span>}
        </div>
        <Navigation isCollapsed={isCollapsed} />
      </aside>

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex h-14 shrink-0 items-center gap-2 border-b border-zinc-200 bg-white px-3 sm:px-4">
          <Button variant="ghost" size="icon" aria-label="Mở menu" className="lg:hidden" onClick={() => setIsMenuOpen(true)}>
            <Menu className="size-5" strokeWidth={1.75} aria-hidden />
          </Button>
          <Button
            variant="ghost"
            size="icon"
            aria-label={isCollapsed ? "Mở rộng menu" : "Thu gọn menu"}
            className="max-lg:hidden"
            onClick={() => setIsCollapsed((value) => !value)}
          >
            <CollapseIcon className="size-5" strokeWidth={1.75} aria-hidden />
          </Button>
          <span className="ml-auto text-sm font-medium tabular-nums">{user?.phone}</span>
          <Button variant="ghost" aria-label="Đổi mật khẩu" className="px-2.5" onClick={() => setIsChangingPassword(true)}>
            <KeyRound className="size-4" strokeWidth={1.75} aria-hidden />
            <span className="hidden sm:inline">Đổi mật khẩu</span>
          </Button>
          <Button variant="ghost" aria-label="Đăng xuất" className="px-2.5" loading={isLoggingOut} onClick={handleLogout}>
            {!isLoggingOut && <LogOut className="size-4" strokeWidth={1.75} aria-hidden />}
            <span className="hidden sm:inline">Đăng xuất</span>
          </Button>
        </header>
        <main className="min-h-0 flex-1 overflow-y-auto p-3 sm:p-6">{children}</main>
      </div>

      {isMenuOpen && (
        <Overlay title="Quản lý kho hàng" placement="left" onClose={() => setIsMenuOpen(false)}>
          <Navigation onNavigate={() => setIsMenuOpen(false)} />
        </Overlay>
      )}
      {isChangingPassword && <ChangePasswordDialog onClose={() => setIsChangingPassword(false)} />}
    </div>
  );
}
