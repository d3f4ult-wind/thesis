import type { Metadata } from "next";
import { SettingsView } from "@/components/shops/settings-view";

export const metadata: Metadata = { title: "Nhiều hơn" };

export default function SettingsPage() {
  return <SettingsView />;
}
