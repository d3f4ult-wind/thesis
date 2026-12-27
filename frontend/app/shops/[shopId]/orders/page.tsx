import type { Metadata } from "next";
import { OrdersView } from "@/components/sales/orders-view";

export const metadata: Metadata = { title: "Đơn hàng" };

export default function OrdersPage() {
  return <OrdersView />;
}
