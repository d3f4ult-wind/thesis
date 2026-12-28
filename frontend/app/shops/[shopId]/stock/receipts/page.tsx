import type { Metadata } from "next";
import { StockReceiptsView } from "@/components/stock/stock-receipts-view";

export const metadata: Metadata = { title: "Nhập hàng" };

interface StockReceiptsPageProps {
  searchParams: Promise<{ product?: string | string[] }>;
}

/** Các phiếu nhập hàng và nút lập phiếu mới. Có ?product=ID thì mở luôn phiếu mới với món đó. */
export default async function StockReceiptsPage({ searchParams }: StockReceiptsPageProps) {
  const { product } = await searchParams;
  return <StockReceiptsView productId={typeof product === "string" ? product : ""} />;
}
