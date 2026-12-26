import type { Metadata } from "next";
import { ShoppingCart } from "lucide-react";
import { RoleGuard } from "@/components/auth/role-guard";
import { SimpleShell } from "@/components/layout/simple-shell";
import { ManageLink } from "@/components/sales/manage-link";
import { StateMessage } from "@/components/ui/state-message";

export const metadata: Metadata = { title: "Bán hàng" };

interface SalesPageProps {
  searchParams: Promise<{ shop_id?: string | string[] }>;
}

export default async function SalesPage({ searchParams }: SalesPageProps) {
  const { shop_id: shopId } = await searchParams;
  return (
    <RoleGuard>
      <SimpleShell hasHomeLink headerActions={typeof shopId === "string" && <ManageLink shopId={shopId} />}>
        <StateMessage
          icon={ShoppingCart}
          title="Chưa có màn bán hàng"
          description="Chức năng này đang được phát triển."
        />
      </SimpleShell>
    </RoleGuard>
  );
}
