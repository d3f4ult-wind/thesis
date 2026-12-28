"use client";

/**
 * TRANG ĐẦU: đưa thẳng người dùng tới chỗ cần làm, không bắt chọn thêm.
 *   - Quản trị viên -> trang Tài khoản.
 *   - Làm ở đúng một cửa hàng (trường hợp của quán) -> trang Bán hàng của cửa hàng đó.
 *   - Làm ở nhiều cửa hàng, hoặc chưa làm ở đâu -> trang chọn cửa hàng.
 */
import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { LoaderCircle } from "lucide-react";
import { useSession } from "@/components/auth/use-session";
import { ShopPicker } from "@/components/shops/shop-picker";
import { canWork } from "@/lib/roles";
import { getShops } from "@/lib/shops";
import { useQuery } from "@/lib/use-query";

export function FunctionPicker() {
  const router = useRouter();
  const { user } = useSession();
  const isAdmin = user?.isAdmin === true;
  // Quản trị viên không thuộc cửa hàng nào nên không cần hỏi máy chủ
  const { data, error } = useQuery(`home:${isAdmin}`, async (signal) => (isAdmin ? [] : getShops(signal)));
  const shops = data?.filter((shop) => canWork(shop.role_code));
  const target = isAdmin ? "/admin/accounts" : shops?.length === 1 ? `/shops/${shops[0].id}/sales` : null;

  useEffect(() => {
    if (target) router.replace(target);
  }, [target, router]);

  if (error || (shops && !target)) return <ShopPicker />;
  return (
    <div role="status" aria-label="Đang mở" className="flex justify-center py-24">
      <LoaderCircle className="size-6 animate-spin text-amber-700" strokeWidth={1.75} aria-hidden />
    </div>
  );
}
