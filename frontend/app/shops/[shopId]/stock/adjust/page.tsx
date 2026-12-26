import type { Metadata } from "next";
import { StockAdjustView } from "@/components/stock/stock-adjust-view";

export const metadata: Metadata = { title: "Điều chỉnh kho" };

export default function StockAdjustPage() {
  return <StockAdjustView />;
}
