"use client";

/** Trang chọn cửa hàng, chỉ gặp khi một người làm ở từ hai cửa hàng trở lên. */
import { CircleAlert, Store } from "lucide-react";
import { Button } from "@/components/ui/button";
import { LinkCard } from "@/components/ui/link-card";
import { Skeleton } from "@/components/ui/skeleton";
import { StateMessage } from "@/components/ui/state-message";
import { canWork, isManagerCode } from "@/lib/roles";
import { getShops } from "@/lib/shops";
import { useQuery } from "@/lib/use-query";

export function ShopPicker() {
  const { data, error, reload } = useQuery("shops", getShops);
  const shops = data?.filter((shop) => canWork(shop.role_code));

  return (
    <>
      <h1 className="mb-5 text-xl font-semibold">Chọn cửa hàng</h1>
      {error ? (
        <StateMessage
          icon={CircleAlert}
          title="Không tải được danh sách cửa hàng"
          description={error}
          action={<Button onClick={reload}>Thử lại</Button>}
        />
      ) : shops?.length === 0 ? (
        <StateMessage
          icon={Store}
          title="Bạn chưa làm ở cửa hàng nào"
          description="Hãy nhờ quản trị viên thêm bạn vào cửa hàng, rồi bấm Tải lại."
          action={<Button onClick={reload}>Tải lại</Button>}
        />
      ) : (
        <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
          {shops
            ? shops.map((shop) => (
                <LinkCard
                  key={shop.id}
                  href={`/shops/${shop.id}/sales`}
                  icon={Store}
                  title={shop.name}
                  description={isManagerCode(shop.role_code) ? "Bạn là chủ cửa hàng" : "Bạn là nhân viên"}
                />
              ))
            : Array.from({ length: 3 }, (_, index) => <Skeleton key={index} className="h-20" />)}
        </div>
      )}
    </>
  );
}
