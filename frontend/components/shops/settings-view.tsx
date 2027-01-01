"use client";

import { useState } from "react";
import { History, Sparkles, Store } from "lucide-react";
import { AiDialog } from "@/components/shops/ai-dialog";
import { useShop } from "@/components/shops/shop-context";
import { ShopInfoDialog } from "@/components/shops/shop-info-dialog";
import { CARD_LINK_CLASS, CardContent, LinkCard } from "@/components/ui/link-card";
import { useToast } from "@/components/ui/toast";
import { updateShop } from "@/lib/shops";
import type { ShopInfoRequest } from "@/types/warehouse";

export function SettingsView() {
  const { shop, reloadShop } = useShop();
  const showToast = useToast();
  const [dialog, setDialog] = useState<"info" | "ai" | null>(null);

  async function handleInfo(body: ShopInfoRequest) {
    await updateShop(shop.id, body);
    setDialog(null);
    showToast("Đã cập nhật thông tin cửa hàng.");
    reloadShop();
  }

  return (
    <>
      <h1 className="mb-4 text-xl font-semibold">Nhiều hơn</h1>
      <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
        <button type="button" onClick={() => setDialog("info")} className={CARD_LINK_CLASS}>
          <CardContent icon={Store} title="Thông tin cửa hàng" description="Thay đổi tên và địa chỉ cửa hàng" />
        </button>
        <button type="button" onClick={() => setDialog("ai")} className={CARD_LINK_CLASS}>
          <CardContent icon={Sparkles} title="AI" description="Chọn model và nhập API key" />
        </button>
        <LinkCard
          href={`/shops/${shop.id}/settings/history`}
          icon={History}
          title="Lịch sử thao tác"
          description="Xem ai đã thay đổi gì trong cửa hàng"
        />
      </div>
      {dialog === "info" && <ShopInfoDialog shop={shop} onSubmit={handleInfo} onClose={() => setDialog(null)} />}
      {dialog === "ai" && (
        <AiDialog
          shopId={shop.id}
          onSaved={() => {
            setDialog(null);
            showToast("Đã lưu cài đặt AI.");
          }}
          onClose={() => setDialog(null)}
        />
      )}
    </>
  );
}
