"use client";

/**
 * MÀN HÌNH BÁN HÀNG: bên trái tìm món, bên phải là giỏ hàng.
 *
 * Các bước: chọn món -> sửa số lượng, mặc cả giá -> Thanh toán -> nhập tiền khách trả -> máy chủ lưu đơn và trừ kho.
 * Giỏ hàng nhớ trong trình duyệt nên F5 hay đổi người đều không mất.
 */
import { useEffect, useRef, useState } from "react";
import { Printer, Trash2, X } from "lucide-react";
import { OrderEditor } from "@/components/sales/order-editor";
import { PaymentDialog } from "@/components/sales/payment-dialog";
import { SaleProductPicker } from "@/components/sales/sale-product-picker";
import { useShop } from "@/components/shops/shop-context";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { useToast } from "@/components/ui/toast";
import { loadCart, saveCart } from "@/lib/cart";
import { addProduct, createEmptyOrder, draftAmount, draftError, printUrl, syncLines } from "@/lib/sales";
import { formatMoney } from "@/lib/utils";
import type { SaleOrder } from "@/types/sale";
import type { Product } from "@/types/warehouse";

/** Dải xanh báo đơn vừa lưu xong, có nút in hoá đơn ngay. */
function SavedBanner({ shopId, order, onClose }: { shopId: string; order: SaleOrder; onClose: () => void }) {
  const debt = order.total_amount - order.paid_amount;
  return (
    <div
      role="status"
      className="mb-4 flex items-start justify-between gap-3 rounded-xl border border-emerald-200 bg-emerald-50 p-4 text-sm text-emerald-900"
    >
      <div className="space-y-2">
        <p>
          <strong>Đã lưu đơn {order.code}.</strong> Tổng <strong>{formatMoney(order.total_amount)}</strong>
          {debt > 0 ? (
            <>
              , khách còn nợ <strong className="text-rose-700">{formatMoney(debt)}</strong>.
            </>
          ) : (
            ", khách đã trả đủ."
          )}
        </p>
        <a
          href={printUrl(shopId, order.id)}
          target="_blank"
          rel="noopener"
          className="inline-flex h-9 items-center gap-2 rounded-lg border border-emerald-300 bg-white px-3 font-medium hover:bg-emerald-100 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-emerald-500"
        >
          <Printer className="size-4" strokeWidth={1.75} aria-hidden />
          In hóa đơn
        </a>
      </div>
      <Button variant="ghost" size="icon" aria-label="Đóng thông báo" onClick={onClose}>
        <X className="size-4" strokeWidth={1.75} aria-hidden />
      </Button>
    </div>
  );
}

export function SaleScreen() {
  const { shop } = useShop();
  const showToast = useToast();
  // Đọc giỏ đã nhớ. Màn hình này chỉ hiện sau khi đăng nhập xong nên luôn chạy trên trình duyệt, đọc localStorage được
  const [draft, setDraft] = useState(() => loadCart(shop.id));
  const [saved, setSaved] = useState<SaleOrder | null>(null);
  const [version, setVersion] = useState(0);
  const [isPaying, setIsPaying] = useState(false);
  const [isClearing, setIsClearing] = useState(false);
  const topRef = useRef<HTMLDivElement>(null);
  const amount = draftAmount(draft);

  useEffect(() => saveCart(shop.id, draft), [shop.id, draft]);

  function handleSelect(product: Product) {
    setSaved(null);
    setDraft((current) => ({ ...current, lines: addProduct(current.lines, product) }));
  }

  /** Danh sách món vừa tải lại: cập nhật tồn trong giỏ, và nhắc nếu chủ vừa đổi giá món đang nằm trong giỏ. */
  function handleProductsLoaded(products: Product[]) {
    const { lines, repriced } = syncLines(draft.lines, products);
    if (lines !== draft.lines) setDraft({ ...draft, lines });
    if (repriced.length > 0) {
      showToast(`Giá vừa đổi: ${repriced.join(", ")}. Giỏ vẫn để giá cũ, sửa đơn giá nếu cần.`, "error");
    }
  }

  function handlePay() {
    const error = draftError(draft);
    if (error) showToast(error, "error");
    else setIsPaying(true);
  }

  function handleSaved(order: SaleOrder) {
    setIsPaying(false);
    setSaved(order);
    setDraft(createEmptyOrder());
    // Đổi version để danh sách món bên trái tải lại, hiện đúng tồn sau khi bán
    setVersion((value) => value + 1);
    topRef.current?.scrollIntoView({ block: "start" });
  }

  return (
    <div ref={topRef} className="pb-20 lg:pb-0">
      <h1 className="mb-4 text-xl font-semibold">Bán hàng</h1>
      {saved && <SavedBanner shopId={shop.id} order={saved} onClose={() => setSaved(null)} />}
      <div className="grid items-start gap-4 lg:grid-cols-[minmax(0,1fr)_minmax(0,1.25fr)]">
        <SaleProductPicker
          shopId={shop.id}
          version={version}
          className="max-h-80 lg:max-h-[calc(100dvh-19rem)]"
          onLoaded={handleProductsLoaded}
          onSelect={handleSelect}
        />
        <section aria-label="Đơn hàng" className="min-w-0 rounded-xl border border-zinc-200 bg-white p-4 shadow-xs">
          <div className="mb-3 flex min-h-9 items-center justify-between gap-3">
            <h2 className="font-semibold">
              Đơn hàng mới{draft.lines.length > 0 && <span className="tabular-nums"> ({draft.lines.length} món)</span>}
            </h2>
            {draft.lines.length > 0 && (
              <Button variant="ghost" className="h-9 px-2.5 hover:text-rose-700" onClick={() => setIsClearing(true)}>
                <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
                Xóa giỏ
              </Button>
            )}
          </div>
          <OrderEditor draft={draft} onChange={setDraft} />
          <Button className="mt-4 h-12 w-full text-base max-lg:hidden" onClick={handlePay}>
            Thanh toán {draft.lines.length > 0 && formatMoney(amount)}
          </Button>
        </section>
      </div>

      {/* Điện thoại: thanh dính ở đáy màn hình, giỏ dài mấy cũng thấy tổng tiền và nút Thanh toán */}
      <div className="fixed inset-x-0 bottom-0 z-20 flex items-center justify-between gap-3 border-t border-zinc-200 bg-white px-4 py-3 lg:hidden">
        <div>
          <p className="text-xs text-zinc-600">Khách phải trả</p>
          <p className="text-lg font-semibold tabular-nums">{formatMoney(amount)}</p>
        </div>
        <Button className="h-11 px-6" onClick={handlePay}>
          Thanh toán
        </Button>
      </div>

      {isPaying && (
        <PaymentDialog
          shopId={shop.id}
          draft={draft}
          onDraftChange={setDraft}
          onSaved={handleSaved}
          onClose={() => setIsPaying(false)}
        />
      )}
      {isClearing && (
        <ConfirmDialog
          title="Xóa giỏ hàng"
          description={`Bỏ cả ${draft.lines.length} món đang có trong giỏ? Đơn này chưa lưu nên kho không thay đổi.`}
          confirmLabel="Xóa giỏ"
          isDangerous
          onConfirm={async () => {
            setDraft(createEmptyOrder());
            setIsClearing(false);
          }}
          onClose={() => setIsClearing(false)}
        />
      )}
    </div>
  );
}
