import type { Metadata } from "next";
import { ProductDetailView } from "@/components/products/product-detail-view";

export const metadata: Metadata = { title: "Chi tiết sản phẩm" };

export default async function ProductDetailPage({ params }: { params: Promise<{ productId: string }> }) {
  const { productId } = await params;
  return <ProductDetailView key={productId} productId={productId} />;
}
