"use client";

/**
 * CHI TIẾT MỘT ĐƠN HÀNG: các món đã bán, tiền, khách, và các việc làm được với đơn (thu nợ, in, hủy).
 *
 * Đơn đã lưu thì KHÔNG sửa được món hay giá, vì kho đã trừ và khách đã cầm hoá đơn. Bán sai thì chủ hủy đơn rồi lập đơn mới,
 * nhờ vậy lúc nào cũng còn dấu vết.
 */
import { useState } from "react";
import { Ban, HandCoins, PencilLine, Printer } from "lucide-react";
import { CancelOrderDialog } from "@/components/sales/cancel-order-dialog";
import { CollectDebtForm } from "@/components/sales/collect-debt-form";
import { OrderPaymentBadge } from "@/components/sales/order-status-badge";
import { useShop } from "@/components/shops/shop-context";
import { Button } from "@/components/ui/button";
import { FormError } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { TABLE_CLASS } from "@/components/ui/table";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { moneyToWords } from "@/lib/money";
import { getSaleOrder, paymentMethodLabel, printUrl } from "@/lib/sales";
import { cn, formatDateTime, formatMoney, formatNumber } from "@/lib/utils";
import type { SaleOrder } from "@/types/sale";

const CELL_CLASS = "border-b border-zinc-200 px-3 py-2.5";

interface OrderSheetProps {
  order: SaleOrder;
  /** Gọi khi đơn vừa thay đổi (thu nợ, hủy), để danh sách phía sau tải lại. */
  onChanged: () => void;
  onClose: () => void;
}

export function OrderSheet({ order: initialOrder, onChanged, onClose }: OrderSheetProps) {
  const { shop, isManager } = useShop();
  const showToast = useToast();
  const [order, setOrder] = useState(initialOrder);
  const [mode, setMode] = useState<"collect" | "correct" | null>(null);
  const [notice, setNotice] = useState("");
  const [isBusy, setIsBusy] = useState(false);
  const [isCancelling, setIsCancelling] = useState(false);

  const debt = order.total_amount - order.paid_amount;
  const isCancelled = order.status === "CANCELLED";

  function finish(next: SaleOrder, message: string) {
    setOrder(next);
    setMode(null);
    setNotice("");
    showToast(message);
    onChanged();
  }

  async function handleStale(message: string) {
    setMode(null);
    setNotice(message);
    try {
      setOrder(await getSaleOrder(shop.id, order.id));
    } catch (cause) {
      setNotice(errorMessage(cause));
    }
    onChanged();
  }

  return (
    <>
      <Overlay title={`Đơn hàng ${order.code}`} placement="wide" isBusy={isBusy} onClose={onClose}>
        <OverlayBody>
          <FormError message={notice} />
          <div className="flex flex-wrap items-center gap-x-4 gap-y-2 text-sm tabular-nums text-zinc-600">
            <OrderPaymentBadge order={order} />
            <span>{formatDateTime(order.created_at)}</span>
            <span>Người bán: {order.account_name}</span>
            <span>{paymentMethodLabel(order.payment_method)}</span>
          </div>
          {isCancelled && (
            <p className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-sm text-rose-700">
              Đơn đã hủy{order.cancelled_at && ` lúc ${formatDateTime(order.cancelled_at)}`}, hàng đã cộng lại vào kho.
              {order.cancel_reason && ` Lý do: ${order.cancel_reason}`}
            </p>
          )}
          {(order.customer_name || order.customer_phone || order.note) && (
            <dl className="grid grid-cols-[auto_1fr] gap-x-6 gap-y-1.5 text-sm">
              {order.customer_name && (
                <>
                  <dt className="text-zinc-600">Khách</dt>
                  <dd className="break-words font-medium">{order.customer_name}</dd>
                </>
              )}
              {order.customer_phone && (
                <>
                  <dt className="text-zinc-600">SĐT</dt>
                  <dd className="tabular-nums">{order.customer_phone}</dd>
                </>
              )}
              {order.note && (
                <>
                  <dt className="text-zinc-600">Ghi chú</dt>
                  <dd className="whitespace-pre-line break-words">{order.note}</dd>
                </>
              )}
            </dl>
          )}

          <div className="overflow-x-auto rounded-lg border border-zinc-200">
            <table className={TABLE_CLASS}>
              <thead>
                <tr className="bg-zinc-50 text-zinc-600">
                  <th scope="col" className={cn(CELL_CLASS, "font-medium")}>Sản phẩm</th>
                  <th scope="col" className={cn(CELL_CLASS, "text-right font-medium")}>Số lượng</th>
                  <th scope="col" className={cn(CELL_CLASS, "text-right font-medium")}>Đơn giá</th>
                  <th scope="col" className={cn(CELL_CLASS, "text-right font-medium")}>Thành tiền</th>
                </tr>
              </thead>
              <tbody className="[&>tr:last-child>td]:border-b-0">
                {order.products.map((product) => (
                  <tr key={product.id}>
                    <td className={cn(CELL_CLASS, "min-w-40")}>
                      <div className="break-words font-medium">{product.product_name}</div>
                      <div className="font-mono text-xs tabular-nums text-zinc-600">{product.product_code}</div>
                    </td>
                    <td className={cn(CELL_CLASS, "whitespace-nowrap text-right tabular-nums")}>
                      {formatNumber(product.product_quantity)} {product.product_unit_name}
                    </td>
                    <td className={cn(CELL_CLASS, "whitespace-nowrap text-right tabular-nums")}>
                      {formatNumber(product.product_unit_price)}
                      {product.product_unit_price !== product.product_sale_price && (
                        <div className="text-xs text-zinc-600">
                          Niêm yết <s>{formatNumber(product.product_sale_price)}</s>
                        </div>
                      )}
                    </td>
                    <td className={cn(CELL_CLASS, "whitespace-nowrap text-right font-medium tabular-nums")}>
                      {formatNumber(product.line_total)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <dl className="ml-auto grid max-w-sm grid-cols-[1fr_auto] gap-x-6 gap-y-1.5 text-sm tabular-nums">
            {order.discount > 0 && (
              <>
                <dt className="text-zinc-600">Tổng tiền hàng</dt>
                <dd className="text-right">{formatMoney(order.goods_total)}</dd>
                <dt className="text-zinc-600">Giảm giá</dt>
                <dd className="text-right">−{formatMoney(order.discount)}</dd>
              </>
            )}
            <dt className="font-semibold">Tổng cộng</dt>
            <dd className="text-right text-base font-semibold">{formatMoney(order.total_amount)}</dd>
            <dd className="col-span-2 text-right text-xs text-zinc-600">{moneyToWords(order.total_amount)}</dd>
            <dt className="text-zinc-600">Khách đã trả</dt>
            <dd className="text-right">{formatMoney(order.paid_amount)}</dd>
            {!isCancelled && (
              <>
                <dt className="text-zinc-600">Còn nợ</dt>
                <dd className={cn("text-right font-semibold", debt > 0 ? "text-rose-700" : "text-emerald-700")}>
                  {formatMoney(debt)}
                </dd>
              </>
            )}
          </dl>

          {mode && (
            <CollectDebtForm
              key={mode}
              shopId={shop.id}
              order={order}
              isCorrection={mode === "correct"}
              onBusyChange={setIsBusy}
              onSaved={(next) =>
                finish(next, mode === "correct" ? `Đã sửa số đã trả của đơn ${next.code}.` : `Đã thu tiền đơn ${next.code}.`)
              }
              onStale={handleStale}
              onClose={() => setMode(null)}
            />
          )}
        </OverlayBody>
        <OverlayFooter>
          <div className="mr-auto flex flex-wrap gap-2">
            {isManager && !isCancelled && (
              <Button variant="danger" disabled={isBusy} onClick={() => setIsCancelling(true)}>
                <Ban className="size-4" strokeWidth={1.75} aria-hidden />
                Hủy đơn
              </Button>
            )}
            {isManager && !isCancelled && order.paid_amount > 0 && mode !== "correct" && (
              <Button variant="ghost" disabled={isBusy} onClick={() => setMode("correct")}>
                <PencilLine className="size-4" strokeWidth={1.75} aria-hidden />
                Sửa số đã trả
              </Button>
            )}
          </div>
          <a
            href={printUrl(shop.id, order.id)}
            target="_blank"
            rel="noopener"
            className="inline-flex h-10 shrink-0 items-center gap-2 rounded-lg border border-zinc-200 bg-white px-4 text-sm font-medium hover:border-zinc-300 hover:bg-zinc-50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
          >
            <Printer className="size-4" strokeWidth={1.75} aria-hidden />
            In
          </a>
          {!isCancelled && debt > 0 && mode !== "collect" && (
            <Button disabled={isBusy} onClick={() => setMode("collect")}>
              <HandCoins className="size-4" strokeWidth={1.75} aria-hidden />
              Thu nợ
            </Button>
          )}
        </OverlayFooter>
      </Overlay>
      {isCancelling && (
        <CancelOrderDialog
          shopId={shop.id}
          order={order}
          onCancelled={(next) => {
            setIsCancelling(false);
            finish(next, `Đã hủy đơn ${next.code}, hàng đã cộng lại vào kho.`);
          }}
          onClose={() => setIsCancelling(false)}
        />
      )}
    </>
  );
}
