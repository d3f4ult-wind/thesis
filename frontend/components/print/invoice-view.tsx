"use client";

/**
 * TRANG IN HOÁ ĐƠN: thanh công cụ ở trên (khổ giấy, cỡ chữ, tên khách), bản xem trước ở dưới.
 *
 * Tên, SĐT, địa chỉ khách sửa ở đây chỉ để IN, không gửi về máy chủ và không đổi đơn hàng.
 */
import { useSyncExternalStore, useState } from "react";
import { CircleAlert, LoaderCircle, Printer } from "lucide-react";
import { InvoiceSheet, type InvoiceCustomer } from "@/components/print/invoice-sheet";
import { Button } from "@/components/ui/button";
import { SelectField, TextField } from "@/components/ui/field";
import { StateMessage } from "@/components/ui/state-message";
import {
  FONT_SCALES,
  loadInvoiceSettings,
  PAPERS,
  PX_PER_MM,
  saveInvoiceSettings,
  type InvoiceSettings,
  type PaperName,
} from "@/lib/invoice";
import { getSaleOrder } from "@/lib/sales";
import { getShops } from "@/lib/shops";
import { useQuery } from "@/lib/use-query";
import type { SaleOrder } from "@/types/sale";
import type { Shop } from "@/types/warehouse";

function subscribeResize(listener: () => void) {
  window.addEventListener("resize", listener);
  return () => window.removeEventListener("resize", listener);
}

function InvoicePreview({ shop, order }: { shop: Shop; order: SaleOrder }) {
  const [settings, setSettings] = useState(loadInvoiceSettings);
  const [customer, setCustomer] = useState<InvoiceCustomer>({
    name: order.customer_name ?? "",
    phone: order.customer_phone ?? "",
    address: "",
  });
  // Điện thoại: thu nhỏ bản xem trước cho vừa bề ngang, không ảnh hưởng tới bản in
  const screenWidth = useSyncExternalStore(subscribeResize, () => document.documentElement.clientWidth);
  const zoom = Math.min(1, (screenWidth - 24) / (PAPERS[settings.paper].width * PX_PER_MM));
  const isMissingShopInfo = !shop.address || !shop.phone;

  function changeSettings(changes: Partial<InvoiceSettings>) {
    const next = { ...settings, ...changes };
    setSettings(next);
    saveInvoiceSettings(next);
  }

  return (
    <div className="invoice-page min-h-dvh bg-zinc-200">
      <div className="invoice-toolbar border-b border-zinc-300 bg-white p-4 shadow-xs md:sticky md:top-0 md:z-10">
        <div className="mx-auto max-w-5xl space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <h1 className="font-semibold">In hóa đơn {order.code}</h1>
            <Button onClick={() => window.print()}>
              <Printer className="size-4" strokeWidth={1.75} aria-hidden />
              In
            </Button>
          </div>
          <div className="grid grid-cols-2 items-end gap-3 md:grid-cols-6">
            <SelectField
              label="Khổ giấy"
              value={settings.paper}
              onChange={(event) => changeSettings({ paper: event.target.value as PaperName })}
            >
              {Object.entries(PAPERS).map(([name, { label }]) => (
                <option key={name} value={name}>
                  {label}
                </option>
              ))}
            </SelectField>
            <SelectField
              label="Cỡ chữ"
              value={settings.scale}
              onChange={(event) => changeSettings({ scale: Number(event.target.value) })}
            >
              {FONT_SCALES.map((scale) => (
                <option key={scale} value={scale}>
                  {scale}%
                </option>
              ))}
            </SelectField>
            <TextField
              label="Tên khách"
              maxLength={100}
              value={customer.name}
              onChange={(event) => setCustomer({ ...customer, name: event.target.value })}
            />
            <TextField
              label="SĐT khách"
              maxLength={20}
              value={customer.phone}
              onChange={(event) => setCustomer({ ...customer, phone: event.target.value })}
            />
            <TextField
              label="Địa chỉ"
              maxLength={150}
              value={customer.address}
              onChange={(event) => setCustomer({ ...customer, address: event.target.value })}
            />
            <label className="flex h-10 cursor-pointer items-center gap-2 text-sm">
              <input
                type="checkbox"
                checked={settings.isFilled}
                disabled={PAPERS[settings.paper].height === 0}
                onChange={(event) => changeSettings({ isFilled: event.target.checked })}
                className="size-4 accent-yellow-500"
              />
              Kẻ dòng trống
            </label>
          </div>
          {isMissingShopInfo && (
            <p className="text-sm text-amber-800">
              Cửa hàng chưa có địa chỉ hoặc điện thoại nên hóa đơn in dòng chấm để ghi tay. Chủ điền ở trang Cài đặt.
            </p>
          )}
          {order.status === "CANCELLED" && (
            <p className="text-sm text-rose-700">Đơn này đã hủy, tờ in ra có chữ “ĐÃ HỦY”.</p>
          )}
        </div>
      </div>
      <div className="invoice-preview overflow-x-auto px-3 py-5" style={{ zoom }}>
        <InvoiceSheet shop={shop} order={order} customer={customer} settings={settings} />
      </div>
    </div>
  );
}

export function InvoiceView({ shopId, orderId }: { shopId: string; orderId: string }) {
  const { data, error, reload } = useQuery(`invoice:${shopId}:${orderId}`, async (signal) => {
    const [order, shops] = await Promise.all([getSaleOrder(shopId, orderId, signal), getShops(signal)]);
    return { order, shop: shops.find((item) => item.id === shopId) };
  });

  if (error || (data && !data.shop)) {
    return (
      <main className="flex min-h-dvh items-center justify-center">
        <StateMessage
          icon={CircleAlert}
          title="Không mở được hóa đơn"
          description={error || "Bạn không làm ở cửa hàng của đơn này."}
          action={<Button onClick={reload}>Thử lại</Button>}
        />
      </main>
    );
  }
  if (!data?.shop) {
    return (
      <main role="status" aria-label="Đang tải" className="flex min-h-dvh items-center justify-center">
        <LoaderCircle className="size-6 animate-spin text-amber-700" strokeWidth={1.75} aria-hidden />
      </main>
    );
  }
  return <InvoicePreview shop={data.shop} order={data.order} />;
}
