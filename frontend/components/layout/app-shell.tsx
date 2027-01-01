"use client";

import { useState } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { LayoutGrid, Menu, PanelLeftClose, PanelLeftOpen, type LucideIcon } from "lucide-react";
import { AccountMenu } from "@/components/layout/account-menu";
import { Button } from "@/components/ui/button";
import { Overlay } from "@/components/ui/overlay";
import { cn } from "@/lib/utils";
import type { SwitchScope } from "@/types/warehouse";

export interface NavItem {
  href: string;
  label: string;
  icon: LucideIcon;
}

interface NavigationProps {
  items: NavItem[];
  footerItems: NavItem[];
  isCollapsed?: boolean;
  onNavigate?: () => void;
}

function Navigation({ items, footerItems, isCollapsed = false, onNavigate }: NavigationProps) {
  const pathname = usePathname();

  function renderItem({ href, label, icon: Icon }: NavItem) {
    const isActive = pathname === href || pathname.startsWith(`${href}/`);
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
  }

  return (
    <nav aria-label="Menu chính" className="flex min-h-0 flex-1 flex-col overflow-y-auto">
      <div className="flex-1 space-y-1 p-2">{items.map(renderItem)}</div>
      {footerItems.length > 0 && (
        <div className="space-y-1 border-t border-zinc-200 p-2">{footerItems.map(renderItem)}</div>
      )}
    </nav>
  );
}

interface AppShellProps {
  title: string;
  icon: LucideIcon;
  items: NavItem[];
  footerItems?: NavItem[];
  headerActions?: React.ReactNode;
  switchScope?: SwitchScope;
  children: React.ReactNode;
}

export function AppShell({
  title,
  icon: Icon,
  items,
  footerItems = [],
  headerActions,
  switchScope,
  children,
}: AppShellProps) {
  const [isCollapsed, setIsCollapsed] = useState(false);
  const [isMenuOpen, setIsMenuOpen] = useState(false);
  const CollapseIcon = isCollapsed ? PanelLeftOpen : PanelLeftClose;

  return (
    <div className="flex h-dvh">
      <aside
        className={cn(
          "hidden shrink-0 flex-col border-r border-zinc-200 bg-white lg:flex",
          isCollapsed ? "w-16" : "w-60",
        )}
      >
        <div
          title={title}
          className={cn(
            "flex h-14 shrink-0 items-center gap-2.5 border-b border-zinc-200 px-4",
            isCollapsed && "justify-center",
          )}
        >
          <Icon className="size-6 shrink-0 text-amber-700" strokeWidth={1.75} aria-hidden />
          {!isCollapsed && <span className="truncate font-semibold">{title}</span>}
        </div>
        <Navigation items={items} footerItems={footerItems} isCollapsed={isCollapsed} />
      </aside>

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex h-14 shrink-0 items-center gap-1 border-b border-zinc-200 bg-white px-3 sm:gap-2 sm:px-4">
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
          <HeaderLink href="/" label="Chức năng" icon={LayoutGrid} />
          {headerActions}
          <AccountMenu switchScope={switchScope} />
        </header>
        <main className="min-h-0 flex-1 overflow-y-auto p-3 sm:p-6">{children}</main>
      </div>

      {isMenuOpen && (
        <Overlay title={title} placement="left" onClose={() => setIsMenuOpen(false)}>
          <Navigation items={items} footerItems={footerItems} onNavigate={() => setIsMenuOpen(false)} />
        </Overlay>
      )}
    </div>
  );
}

export function HeaderLink({ href, label, icon: Icon }: NavItem) {
  return (
    <Link
      href={href}
      aria-label={label}
      className="inline-flex h-10 items-center gap-2 whitespace-nowrap rounded-lg px-2.5 text-sm font-medium text-zinc-600 hover:bg-zinc-100 hover:text-zinc-900 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
    >
      <Icon className="size-4" strokeWidth={1.75} aria-hidden />
      <span className="hidden md:inline">{label}</span>
    </Link>
  );
}
