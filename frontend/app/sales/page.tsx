import type { Metadata } from "next";
import { ShoppingCart } from "lucide-react";
import { RoleGuard } from "@/components/auth/role-guard";
import { SimpleShell } from "@/components/layout/simple-shell";
import { StateMessage } from "@/components/ui/state-message";

export const metadata: Metadata = { title: "Bán hàng" };

export default function SalesPage() {
  return (
    <RoleGuard>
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
