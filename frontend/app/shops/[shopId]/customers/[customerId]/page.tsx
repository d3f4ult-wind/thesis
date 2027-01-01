import type { Metadata } from "next";
import { CustomerDetailView } from "@/components/customers/customer-detail-view";

export const metadata: Metadata = { title: "Chi tiết khách hàng" };

export default async function CustomerDetailPage({ params }: { params: Promise<{ customerId: string }> }) {
  const { customerId } = await params;
  return <CustomerDetailView key={customerId} customerId={customerId} />;
}
