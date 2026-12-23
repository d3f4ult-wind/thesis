import type { Metadata } from "next";
import { RoleGuard } from "@/components/auth/role-guard";
import { FunctionPicker } from "@/components/home/function-picker";
import { SimpleShell } from "@/components/layout/simple-shell";

export const metadata: Metadata = { title: "Chọn chức năng" };

export default function HomePage() {
  return (
    <RoleGuard>
      <SimpleShell>
        <FunctionPicker />
      </SimpleShell>
    </RoleGuard>
  );
}
