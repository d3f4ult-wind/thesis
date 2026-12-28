"use client";

/**
 * Bọc quanh các trang chỉ dành cho chủ (thống kê, kiểm kê, cài đặt).
 * Menu của nhân viên không có các trang này, nhưng họ vẫn có thể gõ thẳng địa chỉ, lúc đó hiện câu giải thích
 * thay vì một loạt lỗi "không có quyền" từ máy chủ.
 */
import { useRouter } from "next/navigation";
import { ShieldAlert } from "lucide-react";
import { useShop } from "@/components/shops/shop-context";
import { Button } from "@/components/ui/button";
import { StateMessage } from "@/components/ui/state-message";

export function ManagerOnly({ children }: { children: React.ReactNode }) {
  const router = useRouter();
  const { shop, isManager } = useShop();

  if (isManager) return children;
  return (
    <StateMessage
      icon={ShieldAlert}
      title="Trang này chỉ dành cho chủ cửa hàng"
      description="Nếu cần xem, hãy nhờ chủ bấm nút Đổi người ở góc trên và gõ mã PIN."
      action={<Button onClick={() => router.replace(`/shops/${shop.id}/sales`)}>Về trang bán hàng</Button>}
    />
  );
}
