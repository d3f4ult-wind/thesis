"use client";

import { Fragment, useEffect } from "react";
import { useRouter } from "next/navigation";
import { CloudOff, LoaderCircle, ShieldAlert } from "lucide-react";
import { useSession } from "@/components/auth/use-session";
import { Button } from "@/components/ui/button";
import { StateMessage } from "@/components/ui/state-message";
import { restoreSession } from "@/lib/auth";

interface RoleGuardProps {
  isAdminOnly?: boolean;
  isStateKept?: boolean;
  children: React.ReactNode;
}

export function RoleGuard({ isAdminOnly = false, isStateKept = false, children }: RoleGuardProps) {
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

  if (isAdminOnly && !user.isAdmin) {
    return (
      <main className="flex min-h-dvh items-center justify-center">
        <StateMessage
          icon={ShieldAlert}
          title="Bạn không có quyền truy cập"
          description={`Tài khoản ${user.phone} không phải quản trị viên.`}
          action={<Button onClick={() => router.replace("/")}>Về màn chọn chức năng</Button>}
        />
      </main>
    );
  }

  return <Fragment key={isStateKept ? "kept" : user.id}>{children}</Fragment>;
}
