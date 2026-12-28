import type { Metadata } from "next";
import { AdminHistoryView } from "@/components/history/admin-history-view";

export const metadata: Metadata = { title: "Nhật ký tài khoản" };

/** Ai tạo, khóa, đổi mật khẩu tài khoản nào, và các lần bị dò mã PIN. */
export default function AdminHistoryPage() {
  return <AdminHistoryView />;
}
