import type { Metadata } from "next";
import { ProductDetailView } from "@/components/products/product-detail-view";
import { ManagerOnly } from "@/components/shops/manager-only";

export const metadata: Metadata = { title: "Chi tiết sản phẩm" };

/** Xem và sửa một sản phẩm cùng các biến thể, chỉ chủ làm được. */
export default async function ProductDetailPage({ params }: { params: Promise<{ productId: string }> }) {
  const { productId } = await params;
  return (
    <ManagerOnly>
      <ProductDetailView key={productId} productId={productId} />
    </ManagerOnly>
  );
}
