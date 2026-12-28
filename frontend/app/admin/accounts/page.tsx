import type { Metadata } from "next";
import { AccountsView } from "@/components/accounts/accounts-view";

export const metadata: Metadata = { title: "Tài khoản" };

/** Quản lý tài khoản. */
export default function AccountsPage() {
  return <AccountsView />;
}
