import type { Metadata } from "next";
import { RoleGuard } from "@/components/auth/role-guard";
import { InvoiceView } from "@/components/print/invoice-view";
import "./invoice.css";

export const metadata: Metadata = { title: "In hóa đơn" };

interface PrintOrderPageProps {
  searchParams: Promise<{ shop_id?: string | string[]; id?: string | string[] }>;
}

/** Trang in hoá đơn, mở ở thẻ mới từ nút In. Không có menu bên trái, để khi in chỉ còn tờ hoá đơn. */
export default async function PrintOrderPage({ searchParams }: PrintOrderPageProps) {
  const { shop_id: shopId, id } = await searchParams;
  return (
    <RoleGuard>
      <InvoiceView shopId={typeof shopId === "string" ? shopId : ""} orderId={typeof id === "string" ? id : ""} />
    </RoleGuard>
  );
}
