"use client";

import { useState } from "react";
import { KeyRound, LogOut } from "lucide-react";
import { ChangePasswordDialog } from "@/components/auth/change-password-dialog";
import { useLogout } from "@/components/auth/use-logout";
import { useSession } from "@/components/auth/use-session";
import { Button } from "@/components/ui/button";

export function AccountMenu() {
  const { user } = useSession();
  const { isLoggingOut, handleLogout } = useLogout();
  const [isChangingPassword, setIsChangingPassword] = useState(false);

  return (
    <div className="ml-auto flex items-center gap-1 sm:gap-2">
      <span className="text-sm font-medium tabular-nums">{user?.phone}</span>
      <Button variant="ghost" aria-label="Đổi mật khẩu" className="px-2.5" onClick={() => setIsChangingPassword(true)}>
        <KeyRound className="size-4" strokeWidth={1.75} aria-hidden />
        <span className="hidden sm:inline">Đổi mật khẩu</span>
      </Button>
      <Button variant="ghost" aria-label="Đăng xuất" className="px-2.5" loading={isLoggingOut} onClick={handleLogout}>
        {!isLoggingOut && <LogOut className="size-4" strokeWidth={1.75} aria-hidden />}
        <span className="hidden sm:inline">Đăng xuất</span>
      </Button>
      {isChangingPassword && <ChangePasswordDialog onClose={() => setIsChangingPassword(false)} />}
    </div>
  );
}
