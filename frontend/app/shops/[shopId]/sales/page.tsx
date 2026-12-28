import type { Metadata } from "next";
import { SaleScreen } from "@/components/sales/sale-screen";

export const metadata: Metadata = { title: "Bán hàng" };

/** Trang bán hàng, chủ và nhân viên dùng chung. */
export default function SalesPage() {
  return <SaleScreen />;
}
