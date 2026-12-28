import type { Metadata } from "next";
import { ProductsView } from "@/components/products/products-view";

export const metadata: Metadata = { title: "Sản phẩm" };

/** Danh sách sản phẩm. Nhân viên chỉ xem, chủ thêm và sửa được. */
export default function ProductsPage() {
  return <ProductsView />;
}
