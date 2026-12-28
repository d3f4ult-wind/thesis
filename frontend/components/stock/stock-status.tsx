/** Nhãn tồn kho: hết hàng, sắp hết (tồn từ ngưỡng trở xuống), còn hàng. */
import { Badge } from "@/components/ui/badge";

export function StockStatus({ item }: { item: { has_stock: boolean; stock: number; min_stock: number } }) {
  if (!item.has_stock) return <Badge tone="neutral">Không theo dõi</Badge>;
  if (item.stock < 0) return <Badge tone="danger">Tồn âm</Badge>;
  if (item.stock === 0) return <Badge tone="danger">Hết hàng</Badge>;
  if (item.stock <= item.min_stock) return <Badge tone="warning">Sắp hết</Badge>;
  return <Badge tone="success">Còn hàng</Badge>;
}
