"use client";

/** NHẬT KÝ THAO TÁC của cửa hàng, chỉ chủ xem: ai đổi giá, ai hủy đơn, ai kiểm kê, lúc nào, số cũ và số mới. */
import Link from "next/link";
import { SHOP_HISTORY_TYPES } from "@/components/history/history-format";
import { HistoryList } from "@/components/history/history-list";
import { useShop } from "@/components/shops/shop-context";
import { searchHistory } from "@/lib/history";

export function HistoryView() {
  const { shop } = useShop();
  return (
    <div className="flex min-h-full flex-col gap-4 lg:h-full">
      <div className="shrink-0">
        <nav aria-label="Đường dẫn" className="text-sm text-zinc-600">
          <Link
            href={`/shops/${shop.id}/settings`}
            className="rounded hover:text-zinc-900 hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
          >
            Cài đặt
          </Link>
        </nav>
        <h1 className="text-xl font-semibold">Nhật ký thao tác</h1>
        <p className="text-sm text-zinc-600">Chỉ xem. Không ai sửa hay xóa được dòng nào, kể cả chủ.</p>
      </div>
      <HistoryList
        name={shop.id}
        types={SHOP_HISTORY_TYPES}
        emptyDescription="Các lần đổi giá, thu nợ, hủy đơn, nhập hàng, kiểm kê sẽ hiện ở đây."
        onSearch={(body, signal) => searchHistory(shop.id, body, signal)}
      />
    </div>
  );
}
