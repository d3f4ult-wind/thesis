import type { Metadata } from "next";
import { AdminShopsView } from "@/components/shops/admin-shops-view";

export const metadata: Metadata = { title: "Cửa hàng" };

/** Quản lý cửa hàng và người làm trong cửa hàng. */
export default function AdminShopsPage() {
  return <AdminShopsView />;
}
