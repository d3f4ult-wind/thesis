"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { CloudOff, LoaderCircle, ShieldAlert } from "lucide-react";
import { useSession } from "@/components/auth/use-session";
import { Button } from "@/components/ui/button";
import { StateMessage } from "@/components/ui/state-message";
import { restoreSession } from "@/lib/auth";
import { hasRole, ROLES } from "@/lib/roles";

interface RoleGuardProps {
  role?: number;
  children: React.ReactNode;
}

export function RoleGuard({ role, children }: RoleGuardProps) {
  const router = useRouter();
  const { status, user } = useSession();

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

  if (role !== undefined && !hasRole(user.roleCode, role)) {
    return (
      <main className="flex min-h-dvh items-center justify-center">
        <StateMessage
          icon={ShieldAlert}
          title="Bạn không có quyền truy cập"
          description={`Tài khoản ${user.phone} không có vai trò ${ROLES[role].label.toLowerCase()}.`}
          action={<Button onClick={() => router.replace("/")}>Về màn chọn chức năng</Button>}
        />
      </main>
    );
  }

  return children;
}
