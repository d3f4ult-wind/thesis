"use client";

import { useEffect, useRef, useState } from "react";
import { ChevronDown, KeyRound, LogOut } from "lucide-react";
import { ChangePasswordDialog } from "@/components/auth/change-password-dialog";
import { SwitchAccountDialog } from "@/components/auth/switch-account-dialog";
import { useLogout } from "@/components/auth/use-logout";
import { useSession } from "@/components/auth/use-session";
import { SwitchAccountList } from "@/components/layout/switch-account-list";
import { useSwitchAccounts } from "@/components/layout/use-switch-accounts";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import type { SwitchAccount, SwitchScope } from "@/types/warehouse";

export function AccountMenu({ switchScope }: { switchScope?: SwitchScope }) {
  const { user } = useSession();
  const switchAccounts = useSwitchAccounts(switchScope);
  const { isLoggingOut, handleLogout } = useLogout();
  const [isOpen, setIsOpen] = useState(false);
  const [isChangingPassword, setIsChangingPassword] = useState(false);
  const [nextAccount, setNextAccount] = useState<SwitchAccount | null>(null);
  const rootRef = useRef<HTMLDivElement>(null);
  const triggerRef = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    if (!isOpen) return;
    function handlePointerDown(event: PointerEvent) {
      if (!rootRef.current?.contains(event.target as Node)) setIsOpen(false);
    }
    function handleKeyDown(event: KeyboardEvent) {
      if (event.key !== "Escape") return;
      setIsOpen(false);
      triggerRef.current?.focus();
    }
    document.addEventListener("pointerdown", handlePointerDown);
    document.addEventListener("keydown", handleKeyDown);
    return () => {
      document.removeEventListener("pointerdown", handlePointerDown);
      document.removeEventListener("keydown", handleKeyDown);
    };
  }, [isOpen]);

  return (
    <div ref={rootRef} className="relative ml-auto min-w-0">
      <button
        ref={triggerRef}
        type="button"
        aria-expanded={isOpen}
        aria-label={`Tài khoản ${user?.name ?? ""}`}
        onClick={() => setIsOpen((value) => !value)}
        className="flex h-10 w-full max-w-44 items-center gap-2 rounded-lg border border-zinc-200 px-2.5 text-left hover:border-zinc-300 hover:bg-zinc-50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500 sm:max-w-60"
      >
        <span className="min-w-0 flex-1 truncate text-sm font-medium">{user?.name}</span>
        <ChevronDown
          className={cn("size-4 shrink-0 text-zinc-600 transition-transform", isOpen && "rotate-180")}
          strokeWidth={1.75}
          aria-hidden
        />
      </button>

      {isOpen && (
        <div className="absolute right-0 top-full z-30 mt-1.5 w-64 overflow-hidden rounded-xl border border-zinc-200 bg-white shadow-lg">
          {switchScope && (
            <SwitchAccountList
              accounts={switchAccounts.accounts}
              error={switchAccounts.error}
              onReload={switchAccounts.reload}
              onSelect={(account) => {
                setIsOpen(false);
                setNextAccount(account);
              }}
            />
          )}
          <div className="p-1.5">
            <Button
              variant="ghost"
              className="w-full justify-start px-2.5"
              onClick={() => {
                setIsOpen(false);
                setIsChangingPassword(true);
              }}
            >
              <KeyRound className="size-4" strokeWidth={1.75} aria-hidden />
              Đổi mật khẩu
            </Button>
            <Button
              variant="ghost"
              className="w-full justify-start px-2.5"
              loading={isLoggingOut}
              onClick={handleLogout}
            >
              {!isLoggingOut && <LogOut className="size-4" strokeWidth={1.75} aria-hidden />}
              Đăng xuất
            </Button>
          </div>
        </div>
      )}

      {isChangingPassword && <ChangePasswordDialog onClose={() => setIsChangingPassword(false)} />}
      {nextAccount && switchScope && (
        <SwitchAccountDialog account={nextAccount} role={switchScope.role} onClose={() => setNextAccount(null)} />
      )}
    </div>
  );
}
