"use client";

/**
 * THU NỢ và SỬA SỐ ĐÃ TRẢ, nằm trong chi tiết đơn hàng.
 *
 * Thu nợ: gõ số khách trả THÊM, máy tự cộng vào số đã trả.
 * Sửa số đã trả: chỉ chủ thấy, dùng khi lỡ gõ thừa số 0, bắt buộc ghi lý do và được ghi vào nhật ký.
 *
 * Cả hai đều gửi kèm "số đã trả đang hiện trên màn hình". Máy khác vừa thu trước thì máy chủ từ chối, nên hai người
 * cùng thu một đơn không bao giờ bị cộng thành hai lần hay ghi đè lên nhau.
 */
import { useEffect, useRef, useState } from "react";
import { Button } from "@/components/ui/button";
import { FormError, TextField } from "@/components/ui/field";
import { MoneyField } from "@/components/ui/money-field";
import { errorMessage, isConflict } from "@/lib/api";
import { updatePayment } from "@/lib/sales";
import { formatMoney } from "@/lib/utils";
import type { SaleOrder } from "@/types/sale";

interface CollectDebtFormProps {
  shopId: string;
  order: SaleOrder;
  /** true = sửa giảm số đã trả, false = thu thêm. */
  isCorrection: boolean;
  onBusyChange: (isBusy: boolean) => void;
  onSaved: (order: SaleOrder) => void;
  /** Có người khác vừa thu tiền đơn này: tải lại đơn để thấy số mới. */
  onStale: (message: string) => void;
  onClose: () => void;
}

export function CollectDebtForm({
  shopId,
  order,
  isCorrection,
  onBusyChange,
  onSaved,
  onStale,
  onClose,
}: CollectDebtFormProps) {
  const debt = order.total_amount - order.paid_amount;
  const formRef = useRef<HTMLFormElement>(null);
  const [value, setValue] = useState(isCorrection ? "" : String(debt));
  const [reason, setReason] = useState("");
  const [errors, setErrors] = useState<{ value?: string; reason?: string }>({});
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  // Form nằm cuối đơn, đơn dài thì khuất dưới màn hình: cuộn tới để thấy cả nút xác nhận
  useEffect(() => {
    formRef.current?.scrollIntoView({ block: "end" });
    formRef.current?.querySelector<HTMLInputElement>("input")?.focus({ preventScroll: true });
  }, []);

  // Thu thêm thì cộng vào, sửa thì lấy đúng số vừa gõ
  const nextPaid = isCorrection ? Number(value) : order.paid_amount + Number(value);

  function validate(): { value?: string; reason?: string } {
    if (value === "") return { value: "Vui lòng nhập số tiền." };
    if (isCorrection) {
      return {
        value: nextPaid >= order.paid_amount ? "Số mới phải nhỏ hơn số đang ghi. Muốn thu thêm thì bấm Thu nợ." : undefined,
        reason: reason.trim() ? undefined : "Phải ghi lý do để sau này xem lại còn hiểu.",
      };
    }
    if (Number(value) === 0) return { value: "Số tiền phải lớn hơn 0." };
    return { value: nextPaid > order.total_amount ? `Khách chỉ còn nợ ${formatMoney(debt)}.` : undefined };
  }

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextErrors = validate();
    setErrors(nextErrors);
    setError("");
    if (nextErrors.value || nextErrors.reason) return;
    setIsSubmitting(true);
    onBusyChange(true);
    try {
      onSaved(
        await updatePayment(shopId, order.id, {
          paid_amount: nextPaid,
          expected_paid_amount: order.paid_amount,
          reason: isCorrection ? reason.trim() : undefined,
        }),
      );
    } catch (cause) {
      if (isConflict(cause)) onStale(errorMessage(cause));
      else setError(errorMessage(cause));
    } finally {
      setIsSubmitting(false);
      onBusyChange(false);
    }
  }

  return (
    <form
      ref={formRef}
      noValidate
      onSubmit={handleSubmit}
      aria-label={isCorrection ? "Sửa số đã trả" : "Thu nợ"}
      className="space-y-3 rounded-lg border border-yellow-500 bg-yellow-50/60 p-4"
    >
      <h3 className="font-semibold">{isCorrection ? "Sửa số khách đã trả" : "Thu nợ"}</h3>
      <MoneyField
        label={isCorrection ? "Số đúng ra khách đã trả (đ)" : "Khách trả thêm (đ)"}
        disabled={isSubmitting}
        value={value}
        error={errors.value}
        onChange={(next) => {
          setValue(next);
          setErrors({});
        }}
        action={
          !isCorrection && (
            <Button variant="ghost" className="h-7 px-2" onClick={() => setValue(String(debt))}>
              Trả hết nợ
            </Button>
          )
        }
      />
      {isCorrection ? (
        <TextField
          label="Lý do sửa"
          maxLength={200}
          placeholder="Ví dụ: gõ thừa một số 0"
          disabled={isSubmitting}
          value={reason}
          error={errors.reason}
          onChange={(event) => setReason(event.target.value)}
        />
      ) : (
        value !== "" &&
        nextPaid <= order.total_amount && (
          <p className="text-sm tabular-nums text-zinc-600">
            Đã trả {formatMoney(order.paid_amount)} → {formatMoney(nextPaid)}, còn nợ{" "}
            <strong className="text-zinc-900">{formatMoney(order.total_amount - nextPaid)}</strong>
          </p>
        )
      )}
      <FormError message={error} />
      <div className="flex justify-end gap-2">
        <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
          Đóng
        </Button>
        <Button type="submit" loading={isSubmitting}>
          {isCorrection ? "Lưu số mới" : "Xác nhận thu tiền"}
        </Button>
      </div>
    </form>
  );
}
