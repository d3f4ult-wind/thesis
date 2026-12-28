import type { Metadata } from "next";
import { HistoryView } from "@/components/history/history-view";
import { ManagerOnly } from "@/components/shops/manager-only";

export const metadata: Metadata = { title: "Nhật ký thao tác" };

/** Nhật ký thao tác của cửa hàng, chỉ xem, không xóa được. */
export default function HistoryPage() {
  return (
    <ManagerOnly>
      <HistoryView />
    </ManagerOnly>
  );
}
