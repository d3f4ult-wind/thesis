import type { Metadata } from "next";
import { ManagerOnly } from "@/components/shops/manager-only";
import { StatisticsView } from "@/components/statistics/statistics-view";

export const metadata: Metadata = { title: "Thống kê" };

/** Doanh thu, lãi gộp và các bảng thống kê, chỉ chủ xem được. */
export default function StatisticsPage() {
  return (
    <ManagerOnly>
      <StatisticsView />
    </ManagerOnly>
  );
}
