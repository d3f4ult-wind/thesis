import { RoleGuard } from "@/components/auth/role-guard";

/** Mọi trang dưới /shops đều phải đăng nhập. */
export default function ShopsLayout({ children }: { children: React.ReactNode }) {
  return <RoleGuard>{children}</RoleGuard>;
}
