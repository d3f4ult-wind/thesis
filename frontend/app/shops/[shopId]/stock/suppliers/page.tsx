import type { Metadata } from "next";
import { SuppliersView } from "@/components/suppliers/suppliers-view";

export const metadata: Metadata = { title: "Nhà phân phối" };

/** Danh sách nhà phân phối. */
export default function SuppliersPage() {
  return <SuppliersView />;
}
