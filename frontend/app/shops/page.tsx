import type { Metadata } from "next";
import { SimpleShell } from "@/components/layout/simple-shell";
import { ShopPicker } from "@/components/shops/shop-picker";

export const metadata: Metadata = { title: "Chọn cửa hàng" };

/** Chọn cửa hàng, cho người làm ở nhiều nơi. */
export default function ShopsPage() {
  return (
    <SimpleShell>
      <ShopPicker />
    </SimpleShell>
  );
}
