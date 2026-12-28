/** Nhãn loại của một dòng sổ kho. */
import { Badge } from "@/components/ui/badge";
import { STOCK_TYPES } from "@/lib/stock";
import type { StockType } from "@/types/warehouse";

export function StockTypeBadge({ type }: { type: StockType }) {
  const item = STOCK_TYPES.find(({ value }) => value === type);
  return <Badge tone={item?.tone ?? "neutral"}>{item?.label ?? type}</Badge>;
}
