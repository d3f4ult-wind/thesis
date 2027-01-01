"use client";

import { useState } from "react";
import { AdminField } from "@/components/accounts/admin-field";
import { Button } from "@/components/ui/button";
import { TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { useToast } from "@/components/ui/toast";
import { createAccount } from "@/lib/accounts";
import { errorMessage } from "@/lib/api";
import { validateName, validatePassword, validatePhone } from "@/lib/validation";
import type { Account } from "@/types/account";

interface CreateAccountSheetProps {
  onClose: () => void;
  onCreated: (account: Account) => void;
}

export function CreateAccountSheet({ onClose, onCreated }: CreateAccountSheetProps) {
  const showToast = useToast();
  const [name, setName] = useState("");
  const [phone, setPhone] = useState("");
  const [password, setPassword] = useState("");
  const [isAdmin, setIsAdmin] = useState(false);
  const [isActive, setIsActive] = useState(true);
  const [errors, setErrors] = useState<{ name?: string; phone?: string; password?: string }>({});
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextErrors = {
      name: validateName(name, "Tên"),
      phone: validatePhone(phone),
      password: validatePassword(password),
    };
    setErrors(nextErrors);
    if (nextErrors.name || nextErrors.phone || nextErrors.password) return;

    setIsSubmitting(true);
    try {
      onCreated(
        await createAccount({
          name: name.trim(),
          phone: phone.trim(),
          password,
          is_admin: isAdmin,
          is_active: isActive,
        }),
      );
    } catch (cause) {
      showToast(errorMessage(cause), "error");
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title="Tạo tài khoản" placement="right" isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <TextField
            label="Tên"
            autoComplete="off"
            data-autofocus
            value={name}
            error={errors.name}
            onChange={(event) => setName(event.target.value)}
          />
          <TextField
            label="Số điện thoại"
            type="tel"
            autoComplete="off"
            value={phone}
            error={errors.phone}
            onChange={(event) => setPhone(event.target.value)}
            className="tabular-nums"
          />
          <TextField
            label="Mật khẩu (ít nhất 6 ký tự)"
            type="password"
            autoComplete="new-password"
            value={password}
            error={errors.password}
            onChange={(event) => setPassword(event.target.value)}
          />
          <AdminField value={isAdmin} disabled={isSubmitting} onChange={setIsAdmin} />
          <label className="flex cursor-pointer items-center gap-3 text-sm font-medium">
            <input
              type="checkbox"
              checked={isActive}
              onChange={(event) => setIsActive(event.target.checked)}
              className="size-4 accent-yellow-500 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-yellow-500"
            />
            Cho phép đăng nhập ngay
          </label>
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={isSubmitting}>
            Tạo tài khoản
          </Button>
        </OverlayFooter>
      </form>
    </Overlay>
  );
}
