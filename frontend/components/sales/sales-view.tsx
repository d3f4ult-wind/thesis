"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { CircleAlert, ShoppingCart } from "lucide-react";
import { useSession } from "@/components/auth/use-session";
import { SaleScreen } from "@/components/sales/sale-screen";
import { Button } from "@/components/ui/button";
import { LinkCard } from "@/components/ui/link-card";
import { Skeleton } from "@/components/ui/skeleton";
import { StateMessage } from "@/components/ui/state-message";
import { hasRole, ROLE_SALE } from "@/lib/roles";
import { getShops } from "@/lib/shops";
import { useQuery } from "@/lib/use-query";

export function SalesView({ shopId }: { shopId: string | null }) {
  const router = useRouter();
  const { user } = useSession();
  const { data, error, reload } = useQuery(`shops:${user?.id}`, getShops);
  const shops = data?.filter((shop) => hasRole(shop.role_code, ROLE_SALE));
  const shop = shops?.find((item) => item.id === shopId);
  const onlyShopId = !shopId && shops?.length === 1 ? shops[0].id : null;

  useEffect(() => {
    if (onlyShopId) router.replace(`/sales?shop_id=${onlyShopId}`);
  }, [onlyShopId, router]);

  if (error) {
    return (
      <StateMessage
        icon={CircleAlert}
        title="Không tải được danh sách cửa hàng"
        description={error}
        action={<Button onClick={reload}>Thử lại</Button>}
      />
    );
  }
  if (shop) return <SaleScreen key={shop.id} shop={shop} />;
  if (shops?.length === 0) {
    return (
      <StateMessage
        icon={ShoppingCart}
        title="Bạn chưa có vai trò bán hàng"
        description="Liên hệ quản trị viên để được phân vai trò bán hàng trong cửa hàng."
        action={<Button onClick={reload}>Tải lại</Button>}
      />
    );
  }
  return (
    <>
      <h1 className="mb-5 text-xl font-semibold">Chọn cửa hàng để bán</h1>
      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
        {shops && !onlyShopId
          ? shops.map((item) => (
              <LinkCard key={item.id} href={`/sales?shop_id=${item.id}`} icon={ShoppingCart} title={item.name} />
            ))
          : Array.from({ length: 3 }, (_, index) => <Skeleton key={index} className="h-20" />)}
      </div>
    </>
  );
}
