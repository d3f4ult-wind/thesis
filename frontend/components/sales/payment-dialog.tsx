"use client";

/**
 * BƯỚC THANH TOÁN: nhập tên khách, cách trả tiền và số tiền khách trả, rồi mới lưu đơn.
 *
 * Bốn tình huống khi bấm Xác nhận:
 *   1. Lưu được -> báo mã đơn, mở giỏ mới.
 *   2. Có món không đủ hàng -> hiện bảng món thiếu, người bán chọn "Vẫn bán" hoặc quay lại sửa.
 *   3. Đơn này lần trước đã lưu rồi (mạng chập chờn nên không nhận được trả lời) mà giỏ vừa bị sửa -> hỏi lại.
 *   4. Mất mạng -> giữ nguyên giỏ, bấm lại an toàn vì vẫn gửi cùng một mã.
 */
import { useState } from "react";
import Link from "next/link";
import { TriangleAlert } from "lucide-react";
import { Button } from "@/components/ui/button";
import { FormError, TextAreaField, TextField } from "@/components/ui/field";
import { MoneyField } from "@/components/ui/money-field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { errorMessage, isConflict, isNetworkError } from "@/lib/api";
import { moneyToWords } from "@/lib/money";
import { createRequestId } from "@/lib/request-id";
import { createSaleOrder, draftAmount, PAYMENT_METHODS, toCreateRequest, type OrderDraft } from "@/lib/sales";
import { cn, formatMoney, formatNumber } from "@/lib/utils";
import { validateContactPhone } from "@/lib/validation";
import type { PaymentMethod, SaleOrder, SaleOrderShortage } from "@/types/sale";

interface PaymentDialogProps {
  shopId: string;
  draft: OrderDraft;
  onDraftChange: (draft: OrderDraft) => void;
  onSaved: (order: SaleOrder) => void;
  onClose: () => void;
}

/** Dòng tóm tắt dưới ô tiền: trả đủ, còn nợ bao nhiêu, hay nợ hết. */
function DebtStatus({ amount, paid }: { amount: number; paid: string }) {
  const value = Number(paid);
  if (paid === "" || value > amount) return null;
  const debt = amount - value;
  return (
    <p
      aria-live="polite"
      className={cn(
        "rounded-lg border px-3 py-2 text-sm font-medium",
        debt === 0
          ? "border-emerald-200 bg-emerald-50 text-emerald-800"
          : value === 0
            ? "border-rose-200 bg-rose-50 text-rose-700"
            : "border-amber-200 bg-amber-50 text-amber-800",
      )}
    >
      {debt === 0 ? "Khách trả đủ." : value === 0 ? "Khách nợ toàn bộ: " : "Khách còn nợ: "}
      {debt > 0 && <span className="tabular-nums">{formatMoney(debt)}</span>}
    </p>
  );
}

export function PaymentDialog({ shopId, draft, onDraftChange, onSaved, onClose }: PaymentDialogProps) {
  const amount = draftAmount(draft);
  const [method, setMethod] = useState<PaymentMethod>("CASH");
  // Mở ra điền sẵn "trả đủ" vì đa số khách trả hết. Xoá ô đi thì là chưa nhập, không tự hiểu là trả đủ hay chưa trả
  const [paid, setPaid] = useState(String(amount));
  const [paidError, setPaidError] = useState("");
  const [phoneError, setPhoneError] = useState<string>();
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [shortages, setShortages] = useState<SaleOrderShortage[] | null>(null);
  const [savedCode, setSavedCode] = useState<string | null>(null);

  const debt = amount - Number(paid);
  const needsName = paid !== "" && debt > 0 && !draft.customerName.trim();

  function checkPaid(): string {
    if (paid === "") return "Chưa nhập số tiền khách trả. Chưa trả đồng nào thì bấm Nợ hết.";
    return Number(paid) > amount ? "Tiền khách trả không được lớn hơn tổng đơn." : "";
  }

  async function save(source: OrderDraft, allowNegativeStock: boolean) {
    setError("");
    setIsSubmitting(true);
    try {
      onSaved(await createSaleOrder(shopId, toCreateRequest(source, { method, paid: Number(paid) }, allowNegativeStock)));
    } catch (cause) {
      setIsSubmitting(false);
      if (isConflict(cause) && Array.isArray(cause.data.shortages)) {
        setShortages(cause.data.shortages as SaleOrderShortage[]);
      } else if (isConflict(cause) && typeof cause.data.saved_order_code === "string") {
        setSavedCode(cause.data.saved_order_code);
      } else if (isNetworkError(cause)) {
        setError("Mất kết nối khi đang lưu. Kiểm tra mạng rồi bấm Xác nhận lại, bấm lại không tạo đơn trùng.");
      } else {
        setError(errorMessage(cause));
      }
    }
  }

  function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextPaidError = checkPaid();
    const nextPhoneError = validateContactPhone(draft.customerPhone);
    setPaidError(nextPaidError);
    setPhoneError(nextPhoneError);
    if (!nextPaidError && !nextPhoneError) void save(draft, false);
  }

  if (savedCode) {
    return (
      <Overlay title="Đơn này đã lưu trước đó" isBusy={isSubmitting} onClose={() => setSavedCode(null)}>
        <OverlayBody>
          <p className="text-sm text-zinc-600">
            Lần bấm trước máy chủ đã lưu thành đơn <strong className="text-zinc-900">{savedCode}</strong>, nhưng sau đó
            giỏ hàng bị sửa nên nội dung không còn giống.
          </p>
          <p className="text-sm text-zinc-600">
            Nếu đây vẫn là khách đó thì đừng lưu thêm, hãy mở{" "}
            <Link href={`/shops/${shopId}/orders`} className="font-medium text-amber-700 hover:underline">
              trang Đơn hàng
            </Link>{" "}
            xem lại đơn {savedCode}. Nếu là khách khác thì lưu thành đơn mới.
          </p>
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={() => setSavedCode(null)}>
            Để tôi xem lại
          </Button>
          <Button
            loading={isSubmitting}
            onClick={() => {
              // Đổi mã giỏ thì máy chủ mới coi đây là đơn khác
              const next = { ...draft, requestId: createRequestId() };
              onDraftChange(next);
              setSavedCode(null);
              void save(next, false);
            }}
          >
            Đây là đơn khác, lưu thêm
          </Button>
        </OverlayFooter>
      </Overlay>
    );
  }

  if (shortages) {
    return (
      <Overlay title="Có món không đủ hàng" isBusy={isSubmitting} onClose={() => setShortages(null)}>
        <OverlayBody>
          <p className="flex gap-2 text-sm text-zinc-600">
            <TriangleAlert className="mt-0.5 size-4 shrink-0 text-amber-700" strokeWidth={1.75} aria-hidden />
            Số trong máy ít hơn số đang bán. Nếu hàng thật vẫn còn trên kệ thì bấm Vẫn bán, tồn sẽ thành số âm và chủ
            kiểm kê lại sau.
          </p>
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-zinc-200 text-left text-zinc-600">
                <th scope="col" className="py-2 font-medium">Sản phẩm</th>
                <th scope="col" className="py-2 text-right font-medium">Cần bán</th>
                <th scope="col" className="py-2 text-right font-medium">Còn trong máy</th>
              </tr>
            </thead>
            <tbody>
              {shortages.map((item) => (
                <tr key={item.product_id} className="border-b border-zinc-200">
                  <td className="break-words py-2 font-medium">{item.product_name}</td>
                  <td className="py-2 text-right tabular-nums">{formatNumber(item.requested)}</td>
                  <td className="py-2 text-right font-medium tabular-nums text-rose-700">
                    {formatNumber(item.stock)} {item.unit_name}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          <FormError message={error} />
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Quay lại sửa
          </Button>
          <Button loading={isSubmitting} onClick={() => save(draft, true)}>
            Vẫn bán
          </Button>
        </OverlayFooter>
      </Overlay>
    );
  }

  return (
    <Overlay title="Thanh toán" isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <div className="rounded-lg bg-yellow-50 px-4 py-3 text-center">
            <p className="text-sm text-zinc-600">Khách phải trả</p>
            <p className="text-2xl font-semibold tabular-nums">{formatMoney(amount)}</p>
            <p className="text-xs text-zinc-600">{moneyToWords(amount)}</p>
          </div>
          <fieldset disabled={isSubmitting} className="min-w-0 space-y-4">
            <div role="radiogroup" aria-label="Cách trả tiền" className="grid grid-cols-2 gap-2">
              {PAYMENT_METHODS.map(({ value, label }) => (
                <button
                  key={value}
                  type="button"
                  role="radio"
                  aria-checked={method === value}
                  onClick={() => setMethod(value)}
                  className={cn(
                    "h-10 rounded-lg border text-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500",
                    method === value
                      ? "border-yellow-500 bg-yellow-100/70 font-medium text-yellow-800"
                      : "border-zinc-200 text-zinc-600 hover:bg-zinc-50",
                  )}
                >
                  {label}
                </button>
              ))}
            </div>
            <MoneyField
              label="Khách trả (đ)"
              autoFocus
              value={paid}
              error={paidError}
              onChange={(value) => {
                setPaid(value);
                setPaidError("");
              }}
              action={
                <span className="flex gap-1">
                  <Button variant="ghost" className="h-7 px-2" onClick={() => { setPaid(String(amount)); setPaidError(""); }}>
                    Trả đủ
                  </Button>
                  <Button variant="ghost" className="h-7 px-2" onClick={() => { setPaid("0"); setPaidError(""); }}>
                    Nợ hết
                  </Button>
                </span>
              }
            />
            <DebtStatus amount={amount} paid={paid} />
            <div className="grid grid-cols-2 gap-4">
              <TextField
                label="Tên khách"
                maxLength={100}
                autoComplete="off"
                value={draft.customerName}
                onChange={(event) => onDraftChange({ ...draft, customerName: event.target.value })}
              />
              <TextField
                label="SĐT khách"
                type="tel"
                maxLength={20}
                autoComplete="off"
                value={draft.customerPhone}
                error={phoneError}
                onChange={(event) => onDraftChange({ ...draft, customerPhone: event.target.value })}
                className="tabular-nums"
              />
            </div>
            {needsName && (
              <p className="text-sm text-amber-800">Khách còn nợ, nên ghi tên và SĐT để sau này còn tìm lại đơn.</p>
            )}
            <TextAreaField
              label="Ghi chú"
              rows={2}
              maxLength={255}
              value={draft.note}
              onChange={(event) => onDraftChange({ ...draft, note: event.target.value })}
            />
            <FormError message={error} />
          </fieldset>
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Quay lại
          </Button>
          <Button type="submit" loading={isSubmitting}>
            Xác nhận
          </Button>
        </OverlayFooter>
      </form>
    </Overlay>
  );
}
