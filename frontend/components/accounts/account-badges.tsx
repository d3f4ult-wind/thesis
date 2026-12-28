/** Nhãn màu của tài khoản: loại tài khoản và trạng thái. */
import { Badge } from "@/components/ui/badge";

export function StatusBadge({ isActive }: { isActive: boolean }) {
  return <Badge tone={isActive ? "success" : "danger"}>{isActive ? "Đang hoạt động" : "Đã khóa"}</Badge>;
}

export function AdminBadge({ isAdmin }: { isAdmin: boolean }) {
  return <Badge tone={isAdmin ? "warning" : "neutral"}>{isAdmin ? "Quản trị viên" : "Người bán"}</Badge>;
}
