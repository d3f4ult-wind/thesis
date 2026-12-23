"use client";

import { CircleAlert, Store } from "lucide-react";
import { Button } from "@/components/ui/button";
import { LinkCard } from "@/components/ui/link-card";
import { Skeleton } from "@/components/ui/skeleton";
import { StateMessage } from "@/components/ui/state-message";
import { getShops } from "@/lib/shops";
import { useQuery } from "@/lib/use-query";
import { formatDateTime } from "@/lib/utils";

export function ShopPicker() {
  const { data: shops, error, reload } = useQuery("shops", getShops);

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
          title="Bạn chưa có cửa hàng nào"
          description="Liên hệ quản trị viên để được tạo cửa hàng, sau đó tải lại danh sách."
          action={<Button onClick={reload}>Tải lại</Button>}
        />
      ) : (
        <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
          {shops
            ? shops.map((shop) => (
                <LinkCard
                  key={shop.id}
                  href={`/shops/${shop.id}/products`}
                  icon={Store}
                  title={shop.name}
                  description={`Tạo lúc ${formatDateTime(shop.created_at)}`}
                />
              ))
            : Array.from({ length: 3 }, (_, index) => <Skeleton key={index} className="h-20" />)}
        </div>
      )}
    </>
  );
}
