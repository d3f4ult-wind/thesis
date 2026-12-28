"use client";

/** Tự đổi mã PIN. Phải gõ lại mật khẩu, để người mượn máy đang mở sẵn không tự ý đổi PIN của mình. */
import { useState } from "react";
import { PinField } from "@/components/auth/pin-field";
import { Button } from "@/components/ui/button";
import { TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { changePin } from "@/lib/auth";
import { validatePin } from "@/lib/validation";

export function ChangePinDialog({ onClose }: { onClose: () => void }) {
  const showToast = useToast();
  const [password, setPassword] = useState("");
  const [pin, setPin] = useState("");
  const [confirm, setConfirm] = useState("");
  const [errors, setErrors] = useState<{ password?: string; pin?: string; confirm?: string }>({});
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const next = {
      password: password ? undefined : "Vui lòng nhập mật khẩu hiện tại.",
      pin: validatePin(pin),
      confirm: confirm === pin ? undefined : "Mã PIN nhập lại không khớp.",
    };
    setErrors(next);
    if (next.password || next.pin || next.confirm) return;
    setIsSubmitting(true);
    try {
      await changePin({ current_password: password, new_pin: pin });
      showToast("Đã đổi mã PIN.");
      onClose();
    } catch (cause) {
      showToast(errorMessage(cause), "error");
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title="Đổi mã PIN" isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <p className="text-sm text-zinc-600">Mã PIN dùng để đổi người nhanh trên máy chung của quán.</p>
          <TextField
            label="Mật khẩu hiện tại"
            type="password"
            autoComplete="current-password"
            data-autofocus
            value={password}
            error={errors.password}
            onChange={(event) => setPassword(event.target.value)}
          />
          <PinField label="Mã PIN mới (4 đến 6 số)" value={pin} error={errors.pin} onChange={setPin} />
          <PinField label="Nhập lại mã PIN mới" value={confirm} error={errors.confirm} onChange={setConfirm} />
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={isSubmitting}>
            Đổi mã PIN
          </Button>
        </OverlayFooter>
      </form>
    </Overlay>
  );
}
