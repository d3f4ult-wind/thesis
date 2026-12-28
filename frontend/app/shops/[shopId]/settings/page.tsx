import type { Metadata } from "next";
import { ManagerOnly } from "@/components/shops/manager-only";
import { SettingsView } from "@/components/shops/settings-view";

export const metadata: Metadata = { title: "Cài đặt" };

/** Thông tin in trên hoá đơn và lối vào nhật ký thao tác. */
export default function SettingsPage() {
  return (
    <ManagerOnly>
      <SettingsView />
    </ManagerOnly>
  );
}
