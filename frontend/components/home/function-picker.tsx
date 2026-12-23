"use client";

import { CircleAlert, ShoppingCart, Store, UserCog } from "lucide-react";
import { useSession } from "@/components/auth/use-session";
import { Button } from "@/components/ui/button";
import { LinkCard } from "@/components/ui/link-card";
import { Skeleton } from "@/components/ui/skeleton";
import { StateMessage } from "@/components/ui/state-message";
import { hasRole, ROLE_MANAGE, ROLE_SALE } from "@/lib/roles";
import { getShops } from "@/lib/shops";
import { useQuery } from "@/lib/use-query";

export function FunctionPicker() {
  const { user } = useSession();
  const { data: shops, error, reload } = useQuery("shops", getShops);

  const canManage = shops?.some((shop) => hasRole(shop.role_code, ROLE_MANAGE));
  const canSell = shops?.some((shop) => hasRole(shop.role_code, ROLE_SALE));

  return (
    <>
      <h1 className="mb-5 text-xl font-semibold">Chọn chức năng</h1>
      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
        {user?.isAdmin && (
          <LinkCard
            href="/admin/accounts"
            icon={UserCog}
            title="Quản lý hệ thống"
            description="Tài khoản, phân quyền và cửa hàng"
          />
        )}
        {!shops && !error && <Skeleton className="h-20" />}
        {canManage && (
          <LinkCard
            href="/shops"
            icon={Store}
            title="Quản lý cửa hàng"
            description="Sản phẩm, danh mục và cài đặt cửa hàng"
          />
        )}
        {canSell && (
          <LinkCard href="/sales" icon={ShoppingCart} title="Bán hàng" description="Dành cho nhân viên bán hàng" />
        )}
      </div>
      {error && (
        <StateMessage
          icon={CircleAlert}
          title="Không tải được danh sách cửa hàng"
          description={error}
          action={<Button onClick={reload}>Thử lại</Button>}
        />
      )}
      {shops && !canManage && !canSell && !user?.isAdmin && (
        <StateMessage
          icon={Store}
          title="Bạn chưa có vai trò trong cửa hàng nào"
          description="Liên hệ quản trị viên để được phân vai trò."
          action={<Button onClick={reload}>Tải lại</Button>}
        />
      )}
    </>
  );
}
