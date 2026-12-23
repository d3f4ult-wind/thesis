"use client";

import { useState } from "react";
import { History, Store } from "lucide-react";
import { useShop } from "@/components/shops/shop-context";
import { CARD_LINK_CLASS, CardContent, LinkCard } from "@/components/ui/link-card";
import { NameDialog } from "@/components/ui/name-dialog";
import { useToast } from "@/components/ui/toast";
import { updateShop } from "@/lib/shops";

export function SettingsView() {
  const { shop, reloadShop } = useShop();
  const showToast = useToast();
  const [isEditing, setIsEditing] = useState(false);

  async function handleSubmit(name: string) {
    await updateShop(shop.id, name);
    setIsEditing(false);
    showToast("Đã cập nhật thông tin cửa hàng.");
    reloadShop();
  }

  return (
    <>
      <h1 className="mb-4 text-xl font-semibold">Cài đặt</h1>
      <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
        <button type="button" onClick={() => setIsEditing(true)} className={CARD_LINK_CLASS}>
          <CardContent icon={Store} title="Thông tin cửa hàng" description="Thay đổi tên cửa hàng" />
        </button>
        <LinkCard
          href={`/shops/${shop.id}/settings/history`}
          icon={History}
          title="Lịch sử thao tác"
          description="Xem ai đã thay đổi gì trong cửa hàng"
        />
      </div>
      {isEditing && (
        <NameDialog
          title="Thông tin cửa hàng"
          label="Tên cửa hàng"
          initialValue={shop.name}
          onSubmit={handleSubmit}
          onClose={() => setIsEditing(false)}
        />
      )}
    </>
  );
}
