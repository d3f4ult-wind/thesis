"use client";

import { useId, useState } from "react";
import { Button } from "@/components/ui/button";
import { TextField } from "@/components/ui/field";
import { NumberInput } from "@/components/ui/number-input";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { updateMoneySlip } from "@/lib/money";
import { fromDateTimeInput, toDateTimeInput } from "@/lib/utils";
import type { MoneySlip } from "@/types/money";

interface MoneySlipDialogProps {
  shopId: string;
  slip: MoneySlip;
  onSaved: () => void;
  onClose: () => void;
}

export function MoneySlipDialog({ shopId, slip, onSaved, onClose }: MoneySlipDialogProps) {
  const id = useId();
  const showToast = useToast();
  const initialTime = toDateTimeInput(slip.created_at);
  const [amount, setAmount] = useState(slip.amount);
  const [time, setTime] = useState(initialTime);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const timeError = /^\d{4}-/.test(time) ? undefined : "Vui lòng nhập đủ ngày giờ, năm từ 1 đến 9999.";

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    if (amount === 0 || timeError) return;
    setIsSubmitting(true);
    try {
      await updateMoneySlip(shopId, slip.id, {
        amount,
        created_at: time === initialTime ? undefined : fromDateTimeInput(time),
      });
      onSaved();
    } catch (cause) {
      showToast(errorMessage(cause), "error");
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title="Sửa phiếu tiền" isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <div className="space-y-1.5">
            <label htmlFor={id} className="block text-sm font-medium text-zinc-900">
              Số tiền
            </label>
            <NumberInput
              id={id}
              isSigned
              data-autofocus
              aria-invalid={amount === 0}
              disabled={isSubmitting}
              value={amount}
              onChange={setAmount}
              className="w-full"
            />
            <p className="text-xs text-zinc-600">Số dương là tăng nợ, số âm là giảm nợ. Không được bằng 0.</p>
          </div>
          <TextField
            label="Thời gian"
            type="datetime-local"
            disabled={isSubmitting}
            value={time}
            error={timeError}
            onChange={(event) => setTime(event.target.value)}
          />
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={isSubmitting} disabled={amount === 0 || Boolean(timeError)}>
            Lưu
          </Button>
        </OverlayFooter>
      </form>
    </Overlay>
  );
}
