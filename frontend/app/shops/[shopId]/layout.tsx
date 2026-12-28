import { ShopShell } from "@/components/shops/shop-shell";

interface ShopLayoutProps {
  params: Promise<{ shopId: string }>;
  children: React.ReactNode;
}

/**
 * Khung chung của mọi trang trong một cửa hàng. Next.js giữ nguyên khung này khi chuyển giữa các trang con,
 * nên bấm từ Bán hàng sang Đơn hàng không phải tải lại menu.
 */
export default async function ShopLayout({ params, children }: ShopLayoutProps) {
  const { shopId } = await params;
  return (
    <ShopShell key={shopId} shopId={shopId}>
      {children}
    </ShopShell>
  );
}
