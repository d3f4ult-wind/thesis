"use client";

import { useId, useState } from "react";
import { Button } from "@/components/ui/button";
import { NumberInput } from "@/components/ui/number-input";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { adjustDebt } from "@/lib/money";
import { formatNumber } from "@/lib/utils";
import type { Customer } from "@/types/customer";

interface AdjustDebtDialogProps {
  shopId: string;
  customer: Customer;
  currentDebt: number;
  onSaved: () => void;
  onClose: () => void;
}

export function AdjustDebtDialog({ shopId, customer, currentDebt, onSaved, onClose }: AdjustDebtDialogProps) {
  const id = useId();
  const showToast = useToast();
  const [debt, setDebt] = useState(currentDebt);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const difference = debt - currentDebt;

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    if (difference === 0) return;
    setIsSubmitting(true);
    try {
      await adjustDebt(shopId, customer.id, debt);
      onSaved();
    } catch (cause) {
      showToast(errorMessage(cause), "error");
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title="Điều chỉnh công nợ" isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <div className="text-sm">
            <p className="break-words font-medium">{customer.name}</p>
            <p className="tabular-nums text-zinc-600">Nợ hiện tại: {formatNumber(currentDebt)}</p>
          </div>
          <div className="space-y-1.5">
            <label htmlFor={id} className="block text-sm font-medium text-zinc-900">
              Nợ mới
            </label>
            <NumberInput
              id={id}
              isSigned
              data-autofocus
              disabled={isSubmitting}
              value={debt}
              onChange={setDebt}
              className="w-full"
            />
          </div>
          <p aria-live="polite" className="text-sm tabular-nums text-zinc-600">
            {difference === 0 ? "Công nợ không thay đổi." : `Sẽ tạo phiếu tiền ${formatNumber(difference)}.`}
          </p>
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={isSubmitting} disabled={difference === 0}>
            Lưu công nợ
          </Button>
        </OverlayFooter>
      </form>
    </Overlay>
  );
}
