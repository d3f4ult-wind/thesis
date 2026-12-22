"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { CloudOff, LoaderCircle, ShieldAlert } from "lucide-react";
import { useLogout } from "@/components/auth/use-logout";
import { useSession } from "@/components/auth/use-session";
import { Button } from "@/components/ui/button";
import { StateMessage } from "@/components/ui/state-message";
import { restoreSession } from "@/lib/auth";
import { hasRole, ROLE_ADMIN } from "@/lib/roles";

export function AdminGuard({ children }: { children: React.ReactNode }) {
  const router = useRouter();
  const { status, user } = useSession();
  const { isLoggingOut, handleLogout } = useLogout();

  useEffect(() => {
    if (status === "loading") void restoreSession();
    if (status === "anonymous") router.replace("/login");
  }, [status, router]);

  if (status === "error") {
    return (
      <main className="flex min-h-dvh items-center justify-center">
        <StateMessage
          icon={CloudOff}
          title="Không kết nối được máy chủ"
          description="Chưa thể kiểm tra phiên đăng nhập của bạn."
          action={<Button onClick={() => void restoreSession()}>Thử lại</Button>}
        />
      </main>
    );
  }

  if (!user) {
    return (
      <main role="status" aria-label="Đang tải" className="flex min-h-dvh items-center justify-center">
        <LoaderCircle className="size-6 animate-spin text-amber-700" strokeWidth={1.75} aria-hidden />
      </main>
    );
  }

  if (!hasRole(user.roleCode, ROLE_ADMIN)) {
    return (
      <main className="flex min-h-dvh items-center justify-center">
        <StateMessage
          icon={ShieldAlert}
          title="Bạn không có quyền truy cập"
          description={`Tài khoản ${user.phone} không có vai trò quản trị viên.`}
          action={
            <Button loading={isLoggingOut} onClick={handleLogout}>
              Đăng xuất
            </Button>
          }
        />
      </main>
    );
  }

  return children;
}
