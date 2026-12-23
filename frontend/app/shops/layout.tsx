import { RoleGuard } from "@/components/auth/role-guard";

export default function ShopsLayout({ children }: { children: React.ReactNode }) {
  return <RoleGuard>{children}</RoleGuard>;
}
