/** Nhãn màu của đơn hàng: đã hủy thì ghi Đã hủy, còn lại ghi tình trạng trả tiền. */
import { Badge } from "@/components/ui/badge";
import { ORDER_STATUSES, PAYMENT_STATUSES } from "@/lib/sales";
import type { SaleOrder, SaleOrderStatus } from "@/types/sale";

export function OrderStatusBadge({ status }: { status: SaleOrderStatus }) {
  const item = ORDER_STATUSES.find(({ value }) => value === status);
  return <Badge tone={item?.tone ?? "neutral"}>{item?.label ?? status}</Badge>;
}

export function OrderPaymentBadge({ order }: { order: Pick<SaleOrder, "status" | "payment_status"> }) {
  if (order.status === "CANCELLED") return <OrderStatusBadge status="CANCELLED" />;
  const { label, tone } = PAYMENT_STATUSES[order.payment_status];
  return <Badge tone={tone}>{label}</Badge>;
}
