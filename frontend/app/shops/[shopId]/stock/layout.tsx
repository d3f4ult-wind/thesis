import { StockTabs } from "@/components/stock/stock-tabs";

interface StockLayoutProps {
  params: Promise<{ shopId: string }>;
  children: React.ReactNode;
}

export default async function StockLayout({ params, children }: StockLayoutProps) {
  const { shopId } = await params;
  return (
    <div className="flex min-h-full flex-col gap-4 lg:h-full">
      <div className="shrink-0 space-y-2">
        <h1 className="text-xl font-semibold">Kho</h1>
        <StockTabs shopId={shopId} />
      </div>
      {children}
    </div>
  );
}
