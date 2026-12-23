import { RoleGuard } from "@/components/auth/role-guard";
import { ROLE_MANAGE } from "@/lib/roles";

export default function ShopsLayout({ children }: { children: React.ReactNode }) {
  return <RoleGuard role={ROLE_MANAGE}>{children}</RoleGuard>;
}
