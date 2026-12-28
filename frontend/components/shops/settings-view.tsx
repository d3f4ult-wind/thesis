"use client";

/** TRANG CÀI ĐẶT, chỉ chủ vào: thông tin in trên hóa đơn và nhật ký thao tác. */
import { useState } from "react";
import { History, Store } from "lucide-react";
import { useShop } from "@/components/shops/shop-context";
import { ShopInfoSheet } from "@/components/shops/shop-info-sheet";
import { CARD_LINK_CLASS, CardContent, LinkCard } from "@/components/ui/link-card";
import { useToast } from "@/components/ui/toast";

export function SettingsView() {
  const { shop, reloadShop } = useShop();
  const showToast = useToast();
  const [isEditing, setIsEditing] = useState(false);

  return (
    <>
      <h1 className="mb-4 text-xl font-semibold">Cài đặt</h1>
      <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
        <button type="button" onClick={() => setIsEditing(true)} className={CARD_LINK_CLASS}>
          <CardContent
            icon={Store}
            title="Thông tin cửa hàng"
            description="Tên, địa chỉ, điện thoại in trên hóa đơn, mã số thuế"
          />
        </button>
        <LinkCard
          href={`/shops/${shop.id}/settings/history`}
          icon={History}
          title="Nhật ký thao tác"
          description="Ai đã đổi giá, hủy đơn, kiểm kê, lúc nào"
        />
      </div>
      {isEditing && (
        <ShopInfoSheet
          shop={shop}
          onSaved={() => {
            setIsEditing(false);
            showToast("Đã lưu thông tin cửa hàng.");
            reloadShop();
          }}
          onClose={() => setIsEditing(false)}
        />
      )}
    </>
  );
}
