import type { Metadata } from "next";
import { ShoppingCart } from "lucide-react";
import { RoleGuard } from "@/components/auth/role-guard";
import { SimpleShell } from "@/components/layout/simple-shell";
import { StateMessage } from "@/components/ui/state-message";
import { ROLE_SALE } from "@/lib/roles";

export const metadata: Metadata = { title: "Bán hàng" };

export default function SalesPage() {
  return (
    <RoleGuard role={ROLE_SALE}>
      <SimpleShell hasHomeLink>
        <StateMessage
          icon={ShoppingCart}
          title="Chưa có màn bán hàng"
          description="Chức năng này đang được phát triển."
        />
      </SimpleShell>
    </RoleGuard>
  );
}
