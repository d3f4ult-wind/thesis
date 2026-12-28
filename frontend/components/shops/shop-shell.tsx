"use client";

/**
 * KHUNG TRANG CỦA MỘT CỬA HÀNG: kiểm tra người này có làm ở cửa hàng không, rồi dựng menu theo vai trò.
 *
 * Nhân viên thấy: Bán hàng, Đơn hàng, Sản phẩm (chỉ xem), Kho.
 * Chủ thấy thêm: Thống kê, Cài đặt, và các nút sửa ở những trang chung.
 */
import { useState } from "react";
import { useRouter } from "next/navigation";
import {
  ArrowLeftRight,
  ChartColumn,
  CircleAlert,
  LoaderCircle,
  Package,
  ReceiptText,
  Settings,
  ShoppingCart,
  Store,
  Warehouse,
} from "lucide-react";
import { AppShell, HeaderLink } from "@/components/layout/app-shell";
import { INITIAL_PRODUCT_QUERY } from "@/components/products/use-products";
import { ShopContext } from "@/components/shops/shop-context";
import { Button } from "@/components/ui/button";
import { StateMessage } from "@/components/ui/state-message";
import { canWork, isManagerCode } from "@/lib/roles";
import { getShops } from "@/lib/shops";
import { useQuery } from "@/lib/use-query";

export function ShopShell({ shopId, children }: { shopId: string; children: React.ReactNode }) {
  const router = useRouter();
  const { data, error, reload } = useQuery("shops", getShops);
  const [productQuery, setProductQuery] = useState(INITIAL_PRODUCT_QUERY);
  const shops = data?.filter((item) => canWork(item.role_code));
  const shop = shops?.find((item) => item.id === shopId);

  if (error || (shops && !shop)) {
    return (
      <main className="flex min-h-dvh items-center justify-center">
        <StateMessage
          icon={CircleAlert}
          title="Không mở được cửa hàng"
          description={error || "Cửa hàng không tồn tại, hoặc bạn không làm ở cửa hàng này."}
          action={
            error ? (
              <Button onClick={reload}>Thử lại</Button>
            ) : (
              <Button onClick={() => router.replace("/")}>Về trang đầu</Button>
            )
          }
        />
      </main>
    );
  }

  if (!shops || !shop) {
    return (
      <main role="status" aria-label="Đang tải" className="flex min-h-dvh items-center justify-center">
        <LoaderCircle className="size-6 animate-spin text-amber-700" strokeWidth={1.75} aria-hidden />
      </main>
    );
  }

  const isManager = isManagerCode(shop.role_code);
  return (
    <ShopContext value={{ shop, isManager, reloadShop: reload, productQuery, setProductQuery }}>
      <AppShell
        title={shop.name}
        icon={Store}
        items={[
          { href: `/shops/${shopId}/sales`, label: "Bán hàng", icon: ShoppingCart },
          { href: `/shops/${shopId}/orders`, label: "Đơn hàng", icon: ReceiptText },
          { href: `/shops/${shopId}/products`, label: "Sản phẩm", icon: Package },
          { href: `/shops/${shopId}/stock`, label: "Kho", icon: Warehouse },
          ...(isManager ? [{ href: `/shops/${shopId}/statistics`, label: "Thống kê", icon: ChartColumn }] : []),
        ]}
        footerItems={isManager ? [{ href: `/shops/${shopId}/settings`, label: "Cài đặt", icon: Settings }] : []}
        headerActions={shops.length > 1 && <HeaderLink href="/shops" label="Đổi cửa hàng" icon={ArrowLeftRight} />}
      >
        {children}
      </AppShell>
    </ShopContext>
  );
}
