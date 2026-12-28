import { redirect } from "next/navigation";

interface SalesPageProps {
  searchParams: Promise<{ shop_id?: string | string[] }>;
}

/** Địa chỉ cũ của trang bán hàng ("/sales?shop_id=..."), giữ lại để ai đã đánh dấu trang vẫn mở được. */
export default async function SalesPage({ searchParams }: SalesPageProps) {
  const { shop_id: shopId } = await searchParams;
  redirect(typeof shopId === "string" ? `/shops/${encodeURIComponent(shopId)}/sales` : "/");
}
