import type { Metadata } from "next";
import { AdminShopsView } from "@/components/shops/admin-shops-view";

export const metadata: Metadata = { title: "Cửa hàng" };

export default function AdminShopsPage() {
  return <AdminShopsView />;
}
