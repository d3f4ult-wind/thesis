import type { Metadata } from "next";
import { CreateProductView } from "@/components/products/create-product-view";

export const metadata: Metadata = { title: "Thêm sản phẩm" };

export default function NewProductPage() {
  return <CreateProductView />;
}
