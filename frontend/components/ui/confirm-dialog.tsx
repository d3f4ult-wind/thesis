"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { FormError } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { errorMessage } from "@/lib/api";

interface ConfirmDialogProps {
  title: string;
  description: string;
  confirmLabel: string;
  isDangerous?: boolean;
  onConfirm: () => Promise<void>;
  onClose: () => void;
}

export function ConfirmDialog({
  title,
  description,
  confirmLabel,
  isDangerous = false,
  onConfirm,
  onClose,
}: ConfirmDialogProps) {
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleConfirm() {
    setError("");
    setIsSubmitting(true);
    try {
      await onConfirm();
    } catch (cause) {
      setError(errorMessage(cause));
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title={title} isBusy={isSubmitting} onClose={onClose}>
      <OverlayBody>
        <FormError message={error} />
        <p className="text-sm text-zinc-600">{description}</p>
      </OverlayBody>
      <OverlayFooter>
        <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
          Hủy
        </Button>
        <Button variant={isDangerous ? "danger" : "primary"} loading={isSubmitting} onClick={handleConfirm}>
          {confirmLabel}
        </Button>
      </OverlayFooter>
    </Overlay>
  );
}
