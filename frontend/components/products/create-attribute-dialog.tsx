"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { FormError, TextAreaField, TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { errorMessage } from "@/lib/api";
import { validateName } from "@/lib/validation";

interface CreateAttributeDialogProps {
  onSubmit: (name: string, values: string[]) => Promise<void>;
  onClose: () => void;
}

function parseValues(text: string): string[] {
  const values = new Map<string, string>();
  for (const line of text.split("\n")) {
    const value = line.trim();
    if (value && !values.has(value.toLowerCase())) values.set(value.toLowerCase(), value);
  }
  return [...values.values()];
}

export function CreateAttributeDialog({ onSubmit, onClose }: CreateAttributeDialogProps) {
  const [name, setName] = useState("");
  const [values, setValues] = useState("");
  const [nameError, setNameError] = useState<string>();
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextValues = parseValues(values);
    const nextNameError = validateName(name, "Tên thuộc tính");
    const valueError = nextValues.some((value) => value.length > 255) ? "Mỗi giá trị không được vượt quá 255 ký tự." : "";
    setNameError(nextNameError);
    setError(valueError);
    if (nextNameError || valueError) return;
    setIsSubmitting(true);
    try {
      await onSubmit(name.trim(), nextValues);
    } catch (cause) {
      setError(errorMessage(cause));
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title="Thêm thuộc tính" isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <FormError message={error} />
          <TextField
            label="Tên thuộc tính"
            placeholder="Màu sắc"
            data-autofocus
            value={name}
            error={nameError}
            onChange={(event) => setName(event.target.value)}
          />
          <TextAreaField
            label="Các giá trị (mỗi dòng một giá trị)"
            placeholder={"Đỏ\nXanh"}
            rows={4}
            value={values}
            onChange={(event) => setValues(event.target.value)}
          />
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={isSubmitting}>
            Thêm thuộc tính
          </Button>
        </OverlayFooter>
      </form>
    </Overlay>
  );
}
