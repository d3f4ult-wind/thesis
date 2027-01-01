"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { ArrowLeftRight, ChartColumn, CircleAlert, Ellipsis, LoaderCircle, Package, ReceiptText, ShoppingCart, Store, Users, Warehouse } from "lucide-react";
import { AppShell, HeaderLink } from "@/components/layout/app-shell";
import { INITIAL_PRODUCT_QUERY } from "@/components/products/use-products";
import { ShopContext } from "@/components/shops/shop-context";
import { Button } from "@/components/ui/button";
import { StateMessage } from "@/components/ui/state-message";
import { hasRole, ROLE_MANAGE, ROLE_SALE } from "@/lib/roles";
import { getShops } from "@/lib/shops";
import { useQuery } from "@/lib/use-query";

export function ShopShell({ shopId, children }: { shopId: string; children: React.ReactNode }) {
  const router = useRouter();
  const { data: shops, error, reload } = useQuery("shops", getShops);
  const [productQuery, setProductQuery] = useState(INITIAL_PRODUCT_QUERY);
  const shop = shops?.find((item) => item.id === shopId && hasRole(item.role_code, ROLE_MANAGE));

  if (error || (shops && !shop)) {
    return (
      <main className="flex min-h-dvh items-center justify-center">
        <StateMessage
          icon={CircleAlert}
          title="Không mở được cửa hàng"
          description={error || "Cửa hàng không tồn tại hoặc không thuộc quyền quản lý của bạn."}
          action={
            error ? (
              <Button onClick={reload}>Thử lại</Button>
            ) : (
              <Button onClick={() => router.replace("/shops")}>Chọn cửa hàng khác</Button>
            )
          }
        />
      </main>
    );
  }

  if (!shop) {
    return (
      <main role="status" aria-label="Đang tải" className="flex min-h-dvh items-center justify-center">
        <LoaderCircle className="size-6 animate-spin text-amber-700" strokeWidth={1.75} aria-hidden />
      </main>
    );
  }

  return (
    <ShopContext value={{ shop, reloadShop: reload, productQuery, setProductQuery }}>
      <AppShell
        title={shop.name}
        icon={Store}
        items={[
          ...(hasRole(shop.role_code, ROLE_SALE)
            ? [{ href: `/sales?shop_id=${shopId}`, label: "Bán hàng", icon: ShoppingCart }]
            : []),
          { href: `/shops/${shopId}/products`, label: "Sản phẩm", icon: Package },
          { href: `/shops/${shopId}/orders`, label: "Đơn hàng", icon: ReceiptText },
          { href: `/shops/${shopId}/customers`, label: "Khách hàng", icon: Users },
          { href: `/shops/${shopId}/stock`, label: "Kho", icon: Warehouse },
          { href: `/shops/${shopId}/statistics`, label: "Thống kê", icon: ChartColumn },
        ]}
        footerItems={[{ href: `/shops/${shopId}/settings`, label: "Nhiều hơn", icon: Ellipsis }]}
        headerActions={<HeaderLink href="/shops" label="Đổi cửa hàng" icon={ArrowLeftRight} />}
        switchScope={{ shopId, role: "MANAGE" }}
      >
        {children}
      </AppShell>
    </ShopContext>
  );
}
