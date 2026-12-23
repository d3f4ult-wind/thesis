import { redirect } from "next/navigation";

export default async function ShopPage({ params }: { params: Promise<{ shopId: string }> }) {
  const { shopId } = await params;
  redirect(`/shops/${shopId}/products`);
}
