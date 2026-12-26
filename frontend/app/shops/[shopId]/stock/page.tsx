import type { Metadata } from "next";
import { StockView } from "@/components/stock/stock-view";

export const metadata: Metadata = { title: "Tồn kho" };

export default function StockPage() {
  return <StockView />;
}
