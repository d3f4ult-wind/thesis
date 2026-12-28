"use client";

/** Tự đổi mật khẩu. Đổi xong thì các máy khác đang đăng nhập tài khoản này bị thoát, máy đang dùng thì không. */
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { changePassword } from "@/lib/auth";
import { validatePassword } from "@/lib/validation";

interface Errors {
  current?: string;
  next?: string;
  confirm?: string;
}

export function ChangePasswordDialog({ onClose }: { onClose: () => void }) {
  const showToast = useToast();
  const [current, setCurrent] = useState("");
  const [next, setNext] = useState("");
  const [confirm, setConfirm] = useState("");
  const [errors, setErrors] = useState<Errors>({});
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextErrors: Errors = {
      current: current.trim() ? undefined : "Vui lòng nhập mật khẩu hiện tại.",
      next:
        validatePassword(next) ??
        (next === current ? "Mật khẩu mới phải khác mật khẩu hiện tại." : undefined),
      confirm: confirm === next ? undefined : "Mật khẩu nhập lại không khớp.",
    };
    setErrors(nextErrors);
    if (nextErrors.current || nextErrors.next || nextErrors.confirm) return;

    setIsSubmitting(true);
    try {
      await changePassword({ current_password: current, new_password: next });
      showToast("Đã đổi mật khẩu. Các máy khác đã bị đăng xuất.");
      onClose();
    } catch (cause) {
      showToast(errorMessage(cause), "error");
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title="Đổi mật khẩu" isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <TextField
            label="Mật khẩu hiện tại"
            type="password"
            autoComplete="current-password"
            value={current}
            error={errors.current}
            onChange={(event) => setCurrent(event.target.value)}
          />
          <TextField
            label="Mật khẩu mới (ít nhất 8 ký tự)"
            type="password"
            autoComplete="new-password"
            value={next}
            error={errors.next}
            onChange={(event) => setNext(event.target.value)}
          />
          <TextField
            label="Nhập lại mật khẩu mới"
            type="password"
            autoComplete="new-password"
            value={confirm}
            error={errors.confirm}
            onChange={(event) => setConfirm(event.target.value)}
          />
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={isSubmitting}>
            Đổi mật khẩu
          </Button>
        </OverlayFooter>
      </form>
    </Overlay>
  );
}
