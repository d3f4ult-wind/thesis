"use client";

/**
 * Góc phải trên cùng: tên người đang đăng nhập, nút "Đổi người", và menu đổi PIN, đổi mật khẩu, đăng xuất.
 * Nút "Đổi người" để ngoài menu vì cả nhà bấm nó nhiều lần mỗi ngày.
 */
import { useEffect, useRef, useState } from "react";
import { ChevronDown, Hash, KeyRound, LogOut, UsersRound } from "lucide-react";
import { ChangePasswordDialog } from "@/components/auth/change-password-dialog";
import { ChangePinDialog } from "@/components/auth/change-pin-dialog";
import { SwitchAccountDialog } from "@/components/auth/switch-account-dialog";
import { useLogout } from "@/components/auth/use-logout";
import { useSession } from "@/components/auth/use-session";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";

type Dialog = "switch" | "password" | "pin";

const ITEM_CLASS =
  "flex h-10 w-full items-center gap-2.5 rounded-md px-3 text-left text-sm hover:bg-zinc-100 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-yellow-500 disabled:opacity-50";

export function AccountMenu() {
  const { user } = useSession();
  const { isLoggingOut, handleLogout } = useLogout();
  const [isOpen, setIsOpen] = useState(false);
  const [dialog, setDialog] = useState<Dialog | null>(null);
  const menuRef = useRef<HTMLDivElement>(null);

  // Bấm ra ngoài hoặc bấm phím Esc thì đóng menu
  useEffect(() => {
    if (!isOpen) return;
    function handlePointer(event: PointerEvent) {
      if (!menuRef.current?.contains(event.target as Node)) setIsOpen(false);
    }
    function handleKey(event: KeyboardEvent) {
      if (event.key === "Escape") setIsOpen(false);
    }
    document.addEventListener("pointerdown", handlePointer);
    document.addEventListener("keydown", handleKey);
    return () => {
      document.removeEventListener("pointerdown", handlePointer);
      document.removeEventListener("keydown", handleKey);
    };
  }, [isOpen]);

  function openDialog(next: Dialog) {
    setIsOpen(false);
    setDialog(next);
  }

  if (!user) return null;

  return (
    <div className="ml-auto flex min-w-0 items-center gap-1 sm:gap-2">
      {!user.isAdmin && (
        <Button variant="outline" aria-label="Đổi người" className="h-9 px-3" onClick={() => openDialog("switch")}>
          <UsersRound className="size-4" strokeWidth={1.75} aria-hidden />
          <span className="hidden sm:inline">Đổi người</span>
        </Button>
      )}
      <div ref={menuRef} className="relative min-w-0">
        <Button
          variant="ghost"
          aria-haspopup="menu"
          aria-expanded={isOpen}
          className="max-w-40 px-2.5 text-zinc-900 sm:max-w-60"
          onClick={() => setIsOpen((value) => !value)}
        >
          <span className="truncate">{user.name || user.phone}</span>
          <ChevronDown
            className={cn("size-4 shrink-0 transition-transform", isOpen && "rotate-180")}
            strokeWidth={1.75}
            aria-hidden
          />
        </Button>
        {isOpen && (
          <div
            role="menu"
            className="absolute right-0 top-full z-30 mt-1 w-56 rounded-xl border border-zinc-200 bg-white p-1.5 shadow-md"
          >
            <p className="border-b border-zinc-200 px-3 pb-2 pt-1 text-xs tabular-nums text-zinc-600">{user.phone}</p>
            <div className="pt-1.5">
              {!user.isAdmin && (
                <button type="button" role="menuitem" className={ITEM_CLASS} onClick={() => openDialog("pin")}>
                  <Hash className="size-4" strokeWidth={1.75} aria-hidden />
                  Đổi mã PIN
                </button>
              )}
              <button type="button" role="menuitem" className={ITEM_CLASS} onClick={() => openDialog("password")}>
                <KeyRound className="size-4" strokeWidth={1.75} aria-hidden />
                Đổi mật khẩu
              </button>
              <button
                type="button"
                role="menuitem"
                disabled={isLoggingOut}
                className={ITEM_CLASS}
                onClick={handleLogout}
              >
                <LogOut className="size-4" strokeWidth={1.75} aria-hidden />
                {isLoggingOut ? "Đang đăng xuất…" : "Đăng xuất"}
              </button>
            </div>
          </div>
        )}
      </div>
      {dialog === "switch" && <SwitchAccountDialog currentId={user.id} onClose={() => setDialog(null)} />}
      {dialog === "password" && <ChangePasswordDialog onClose={() => setDialog(null)} />}
      {dialog === "pin" && <ChangePinDialog onClose={() => setDialog(null)} />}
    </div>
  );
}
