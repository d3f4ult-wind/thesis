import type { Metadata } from "next";
import { OrdersView } from "@/components/sales/orders-view";

export const metadata: Metadata = { title: "Đơn hàng" };

interface OrdersPageProps {
  searchParams: Promise<{ unpaid?: string | string[] }>;
}

/** Danh sách đơn hàng: xem lại, thu nợ, in hoá đơn. Chỉ chủ hủy được đơn. Có ?unpaid=1 thì lọc sẵn đơn còn nợ. */
export default async function OrdersPage({ searchParams }: OrdersPageProps) {
  const { unpaid } = await searchParams;
  return <OrdersView isUnpaidOnly={unpaid === "1"} />;
}
