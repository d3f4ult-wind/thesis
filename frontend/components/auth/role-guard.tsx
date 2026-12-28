"use client";

/**
 * CỬA VÀO CỦA CÁC TRANG: chưa đăng nhập thì chuyển sang trang đăng nhập, không phải quản trị viên thì không vào /admin.
 *
 * key={user.id} ở cuối: đổi sang người khác thì React dựng lại toàn bộ trang từ đầu, để số liệu của người trước
 * (ví dụ doanh thu mà chủ vừa xem) không còn sót trên màn hình của nhân viên.
 */
import { Fragment, useEffect } from "react";
import { useRouter } from "next/navigation";
import { CloudOff, LoaderCircle, ShieldAlert } from "lucide-react";
import { useSession } from "@/components/auth/use-session";
import { Button } from "@/components/ui/button";
import { StateMessage } from "@/components/ui/state-message";
import { restoreSession } from "@/lib/auth";

interface RoleGuardProps {
  isAdminOnly?: boolean;
  children: React.ReactNode;
}

export function RoleGuard({ isAdminOnly = false, children }: RoleGuardProps) {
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
          description={`Tài khoản ${user.name || user.phone} không phải quản trị viên.`}
          action={<Button onClick={() => router.replace("/")}>Về trang đầu</Button>}
        />
      </main>
    );
  }

  return <Fragment key={user.id}>{children}</Fragment>;
}
