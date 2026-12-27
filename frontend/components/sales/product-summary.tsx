import { ProductImage } from "@/components/products/product-image";
import { cn, formatNumber } from "@/lib/utils";
import type { Product } from "@/types/warehouse";

export function ProductSummary({ product }: { product: Product }) {
  return (
    <>
      <ProductImage imageUrl={product.image_url} className="size-10" />
      <span className="min-w-0 flex-1">
        <span className="block break-words font-medium">{product.name}</span>
        <span className="font-mono text-xs tabular-nums text-zinc-600">{product.code}</span>
      </span>
      <span className="shrink-0 text-right tabular-nums">
        <span className="block font-medium">{formatNumber(product.sale_price)}</span>
        <span className={cn("text-xs", product.has_stock && product.stock <= 0 ? "text-rose-700" : "text-zinc-600")}>
          {product.has_stock ? `Tồn ${formatNumber(product.stock)}` : "Không theo dõi tồn"}
        </span>
      </span>
    </>
  );
}
