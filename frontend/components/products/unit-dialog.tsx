"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { FormError, TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { errorMessage } from "@/lib/api";
import { validateName } from "@/lib/validation";
import type { ProductUnit } from "@/types/warehouse";

interface UnitDialogProps {
  unit?: ProductUnit;
  baseUnit?: ProductUnit;
  onSubmit: (name: string, conversionRate: number | null) => Promise<void>;
  onClose: () => void;
}

export function UnitDialog({ unit, baseUnit, onSubmit, onClose }: UnitDialogProps) {
  const [name, setName] = useState(unit?.name ?? "");
  const [rate, setRate] = useState(unit?.conversion_rate ? String(unit.conversion_rate) : "");
  const [errors, setErrors] = useState<{ name?: string; rate?: string }>({});
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const title = `${unit ? "Sửa" : "Thêm"} ${baseUnit ? "đơn vị quy đổi" : "đơn vị gốc"}`;

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextErrors = {
      name: validateName(name, "Tên đơn vị"),
      rate: baseUnit && !(Number(rate) > 0) ? "Tỷ lệ quy đổi phải là số nguyên lớn hơn 0." : undefined,
    };
    setErrors(nextErrors);
    setError("");
    if (nextErrors.name || nextErrors.rate) return;
    setIsSubmitting(true);
    try {
      await onSubmit(name.trim(), baseUnit ? Number(rate) : null);
    } catch (cause) {
      setError(errorMessage(cause));
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title={title} isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <FormError message={error} />
          <TextField
            label="Tên đơn vị"
            placeholder={baseUnit ? "Thùng" : "Lon"}
            data-autofocus
            value={name}
            error={errors.name}
            onChange={(event) => setName(event.target.value)}
          />
          {baseUnit ? (
            <TextField
              label={`1 ${name.trim() || "đơn vị này"} bằng bao nhiêu ${baseUnit.name}?`}
              inputMode="numeric"
              autoComplete="off"
              value={rate}
              error={errors.rate}
              onChange={(event) => setRate(event.target.value.replace(/\D/g, "").slice(0, 9))}
              className="tabular-nums"
            />
          ) : (
            <p className="text-sm text-zinc-600">Đơn vị nhỏ nhất, dùng làm mốc cho các đơn vị quy đổi.</p>
          )}
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={isSubmitting}>
            {unit ? "Lưu" : "Thêm đơn vị"}
          </Button>
        </OverlayFooter>
      </form>
    </Overlay>
  );
}
