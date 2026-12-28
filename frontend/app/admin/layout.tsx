import { RoleGuard } from "@/components/auth/role-guard";
import { AdminShell } from "@/components/layout/admin-shell";

/** Mọi trang dưới /admin chỉ quản trị viên mở được. */
export default function AdminLayout({ children }: { children: React.ReactNode }) {
  return (
    <RoleGuard isAdminOnly>
      <AdminShell>{children}</AdminShell>
    </RoleGuard>
  );
}
