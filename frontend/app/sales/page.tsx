import type { Metadata } from "next";
import { RoleGuard } from "@/components/auth/role-guard";
import { SimpleShell } from "@/components/layout/simple-shell";
import { ManageLink } from "@/components/sales/manage-link";
import { SalesView } from "@/components/sales/sales-view";

export const metadata: Metadata = { title: "Bán hàng" };

interface SalesPageProps {
  searchParams: Promise<{ shop_id?: string | string[] }>;
}

export default async function SalesPage({ searchParams }: SalesPageProps) {
  const { shop_id: value } = await searchParams;
  const shopId = typeof value === "string" ? value : null;
  return (
    <RoleGuard isStateKept>
      <SimpleShell
        hasHomeLink
        isWide
        headerActions={shopId && <ManageLink shopId={shopId} />}
        switchScope={shopId ? { shopId, role: "SALE" } : undefined}
      >
        <SalesView shopId={shopId} />
      </SimpleShell>
    </RoleGuard>
  );
}
