import { ShopShell } from "@/components/shops/shop-shell";

interface ShopLayoutProps {
  params: Promise<{ shopId: string }>;
  children: React.ReactNode;
}

export default async function ShopLayout({ params, children }: ShopLayoutProps) {
  const { shopId } = await params;
  return (
    <ShopShell key={shopId} shopId={shopId}>
      {children}
    </ShopShell>
  );
}
