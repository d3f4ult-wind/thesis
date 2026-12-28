import { StockTabs } from "@/components/stock/stock-tabs";

/** Khung của các trang kho: tiêu đề và hàng nút chuyển trang con. */
export default function StockLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="flex min-h-full flex-col gap-4 lg:h-full">
      <div className="shrink-0 space-y-2">
        <h1 className="text-xl font-semibold">Kho</h1>
        <StockTabs />
      </div>
      {children}
    </div>
  );
}
