import type { Metadata } from "next";
import { ManagerOnly } from "@/components/shops/manager-only";
import { StockAdjustView } from "@/components/stock/stock-adjust-view";

export const metadata: Metadata = { title: "Kiểm kê" };

/** Kiểm kê, chỉ chủ làm được. */
export default function StockAdjustPage() {
  return (
    <ManagerOnly>
      <StockAdjustView />
    </ManagerOnly>
  );
}
