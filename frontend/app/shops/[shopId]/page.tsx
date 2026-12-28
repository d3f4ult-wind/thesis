import { redirect } from "next/navigation";

/** Địa chỉ gốc của cửa hàng: chuyển thẳng tới trang bán hàng. */
export default async function ShopPage({ params }: { params: Promise<{ shopId: string }> }) {
  const { shopId } = await params;
  redirect(`/shops/${shopId}/sales`);
}
