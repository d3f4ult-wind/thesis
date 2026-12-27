import { Badge } from "@/components/ui/badge";
import { ORDER_STATUSES } from "@/lib/sales";
import type { SaleOrderStatus } from "@/types/sale";

export function OrderStatusBadge({ status }: { status: SaleOrderStatus }) {
  const item = ORDER_STATUSES.find(({ value }) => value === status);
  return <Badge tone={item?.tone ?? "neutral"}>{item?.label ?? status}</Badge>;
}
