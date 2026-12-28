"use client";

/** Hộp hỏi đúng một cái tên, dùng khi thêm hoặc đổi tên danh mục, thuộc tính. */
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { validateName } from "@/lib/validation";

interface NameDialogProps {
  title: string;
  label: string;
  initialValue?: string;
  submitLabel?: string;
  onSubmit: (value: string) => Promise<void>;
  onClose: () => void;
}

export function NameDialog({
  title,
  label,
  initialValue = "",
  submitLabel = "Lưu",
  onSubmit,
  onClose,
}: NameDialogProps) {
  const showToast = useToast();
  const [value, setValue] = useState(initialValue);
  const [fieldError, setFieldError] = useState<string>();
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextError = validateName(value, label);
    setFieldError(nextError);
    if (nextError) return;
    setIsSubmitting(true);
    try {
      await onSubmit(value.trim());
    } catch (cause) {
      showToast(errorMessage(cause), "error");
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title={title} isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <TextField
            label={label}
            data-autofocus
            value={value}
            error={fieldError}
            onChange={(event) => setValue(event.target.value)}
          />
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={isSubmitting}>
            {submitLabel}
          </Button>
        </OverlayFooter>
      </form>
    </Overlay>
  );
}
