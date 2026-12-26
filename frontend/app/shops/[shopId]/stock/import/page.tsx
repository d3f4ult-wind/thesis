import type { Metadata } from "next";
import { StockSlipsView } from "@/components/stock/stock-slips-view";

export const metadata: Metadata = { title: "Nhập kho" };

export default function StockImportPage() {
  return <StockSlipsView key="import" kind="import" />;
}
