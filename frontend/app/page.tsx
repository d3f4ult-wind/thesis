import type { Metadata } from "next";
import { RoleGuard } from "@/components/auth/role-guard";
import { FunctionPicker } from "@/components/home/function-picker";
import { SimpleShell } from "@/components/layout/simple-shell";

export const metadata: Metadata = { title: "Trang đầu" };

/** Địa chỉ "/". Tự chuyển tới trang phù hợp với từng người, xem FunctionPicker. */
export default function HomePage() {
  return (
    <RoleGuard>
      <SimpleShell>
        <FunctionPicker />
      </SimpleShell>
    </RoleGuard>
  );
}
