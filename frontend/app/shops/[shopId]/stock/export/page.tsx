import type { Metadata } from "next";
import { StockSlipsView } from "@/components/stock/stock-slips-view";

export const metadata: Metadata = { title: "Xuất kho" };

export default function StockExportPage() {
  return <StockSlipsView key="export" kind="export" />;
}
