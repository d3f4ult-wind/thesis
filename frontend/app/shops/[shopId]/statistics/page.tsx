import type { Metadata } from "next";
import { StatisticsView } from "@/components/statistics/statistics-view";

export const metadata: Metadata = { title: "Thống kê" };

export default function StatisticsPage() {
  return <StatisticsView />;
}
