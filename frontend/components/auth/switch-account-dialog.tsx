"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { login } from "@/lib/auth";
import type { ShopRole, SwitchAccount } from "@/types/warehouse";

interface SwitchAccountDialogProps {
  account: SwitchAccount;
  role: ShopRole;
  onClose: () => void;
}

export function SwitchAccountDialog({ account, role, onClose }: SwitchAccountDialogProps) {
  const showToast = useToast();
  const [password, setPassword] = useState("");
  const [fieldError, setFieldError] = useState<string>();
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    if (!password.trim()) {
      setFieldError("Vui lòng nhập mật khẩu.");
      return;
    }
    setFieldError(undefined);
    setIsSubmitting(true);
    try {
      await login({ phone: account.phone, password });
      showToast(`Đã chuyển sang tài khoản ${account.name}.`);
      onClose();
    } catch (cause) {
      showToast(errorMessage(cause), "error");
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title="Chuyển tài khoản" isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <div>
            <p className="break-words font-medium">{account.name}</p>
            <p className="text-sm tabular-nums text-zinc-600">{account.phone}</p>
          </div>
          <TextField
            label="Mật khẩu"
            type="password"
            autoComplete="off"
            data-autofocus
            disabled={isSubmitting}
            value={password}
            error={fieldError}
            onChange={(event) => setPassword(event.target.value)}
          />
          <p className="text-sm text-zinc-600">
            {role === "SALE"
              ? "Đơn đang soạn được giữ lại và sẽ ghi tên tài khoản mới khi lưu."
              : "Nội dung chưa lưu trên trang này sẽ mất."}
          </p>
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={isSubmitting}>
            Chuyển tài khoản
          </Button>
        </OverlayFooter>
      </form>
    </Overlay>
  );
}
