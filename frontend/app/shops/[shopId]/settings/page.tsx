import type { Metadata } from "next";
import { SettingsView } from "@/components/shops/settings-view";

export const metadata: Metadata = { title: "Cài đặt" };

export default function SettingsPage() {
  return <SettingsView />;
}
