import type { Metadata } from "next";
import { StockView } from "@/components/stock/stock-view";

export const metadata: Metadata = { title: "Tồn kho" };

/** Tồn kho hiện tại của từng món. */
export default function StockPage() {
  return <StockView />;
}
