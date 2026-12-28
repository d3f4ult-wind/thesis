import type { Metadata } from "next";
import { CreateProductView } from "@/components/products/create-product-view";
import { ManagerOnly } from "@/components/shops/manager-only";

export const metadata: Metadata = { title: "Thêm sản phẩm" };

/** Thêm sản phẩm mới, chỉ chủ làm được. */
export default function NewProductPage() {
  return (
    <ManagerOnly>
      <CreateProductView />
    </ManagerOnly>
  );
}
