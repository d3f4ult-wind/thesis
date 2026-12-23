import type { Metadata } from "next";
import { SimpleShell } from "@/components/layout/simple-shell";
import { ShopPicker } from "@/components/shops/shop-picker";

export const metadata: Metadata = { title: "Chọn cửa hàng" };

export default function ShopsPage() {
  return (
    <SimpleShell hasHomeLink>
      <ShopPicker />
    </SimpleShell>
  );
}
