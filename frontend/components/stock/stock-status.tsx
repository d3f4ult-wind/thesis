import { Badge } from "@/components/ui/badge";
import type { StockItem } from "@/types/warehouse";

export function StockStatus({ item }: { item: Pick<StockItem, "has_stock" | "stock" | "min_stock" | "max_stock"> }) {
  const { stock, min_stock: minStock, max_stock: maxStock } = item;
  if (!item.has_stock) return <Badge tone="neutral">Chưa bật</Badge>;
  if (stock < 0) return <Badge tone="danger">Tồn âm</Badge>;
  if (stock === 0) return <Badge tone="danger">Hết hàng</Badge>;
  if (minStock !== null && stock < minStock) return <Badge tone="warning">Dưới tối thiểu</Badge>;
  if (maxStock !== null && stock > maxStock) return <Badge tone="warning">Vượt tối đa</Badge>;
  return <Badge tone="success">Còn hàng</Badge>;
}
