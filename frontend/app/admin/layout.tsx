import { RoleGuard } from "@/components/auth/role-guard";
import { AdminShell } from "@/components/layout/admin-shell";
import { ROLE_ADMIN } from "@/lib/roles";

export default function AdminLayout({ children }: { children: React.ReactNode }) {
  return (
    <RoleGuard role={ROLE_ADMIN}>
      <AdminShell>{children}</AdminShell>
    </RoleGuard>
  );
}
