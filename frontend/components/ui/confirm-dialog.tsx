"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { useToast } from "@/components/ui/toast";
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
  const showToast = useToast();
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleConfirm() {
    setIsSubmitting(true);
    try {
      await onConfirm();
    } catch (cause) {
      showToast(errorMessage(cause), "error");
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title={title} isBusy={isSubmitting} onClose={onClose}>
      <OverlayBody>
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
