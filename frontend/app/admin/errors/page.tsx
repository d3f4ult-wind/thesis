import type { Metadata } from "next";
import { ErrorLogsView } from "@/components/history/error-logs-view";

export const metadata: Metadata = { title: "Lỗi hệ thống" };

/** Lỗi bất ngờ của máy chủ. Người dùng đọc mã lỗi, quản trị viên tra ở đây. */
export default function AdminErrorsPage() {
  return <ErrorLogsView />;
}
