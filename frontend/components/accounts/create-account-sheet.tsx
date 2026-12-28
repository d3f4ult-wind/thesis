"use client";

/** Tạo tài khoản mới. Người bán phải có mã PIN để đổi người trên máy chung, quản trị viên thì không có PIN. */
import { useState } from "react";
import { AdminField } from "@/components/accounts/admin-field";
import { PinField } from "@/components/auth/pin-field";
import { Button } from "@/components/ui/button";
import { FormError, TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { createAccount } from "@/lib/accounts";
import { errorMessage } from "@/lib/api";
import { validateName, validatePassword, validatePhone, validatePin } from "@/lib/validation";
import type { Account } from "@/types/account";

interface CreateAccountSheetProps {
  onClose: () => void;
  onCreated: (account: Account) => void;
}

export function CreateAccountSheet({ onClose, onCreated }: CreateAccountSheetProps) {
  const [name, setName] = useState("");
  const [phone, setPhone] = useState("");
  const [password, setPassword] = useState("");
  const [pin, setPin] = useState("");
  const [isAdmin, setIsAdmin] = useState(false);
  const [isActive, setIsActive] = useState(true);
  const [errors, setErrors] = useState<{ name?: string; phone?: string; password?: string; pin?: string }>({});
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextErrors = {
      name: validateName(name, "Tên", 100),
      phone: validatePhone(phone),
      password: validatePassword(password),
      pin: isAdmin ? undefined : validatePin(pin),
    };
    setErrors(nextErrors);
    setError("");
    if (Object.values(nextErrors).some(Boolean)) return;

    setIsSubmitting(true);
    try {
      onCreated(
        await createAccount({
          name: name.trim(),
          phone: phone.trim(),
          password,
          pin: isAdmin ? null : pin,
          is_admin: isAdmin,
          is_active: isActive,
        }),
      );
    } catch (cause) {
      setError(errorMessage(cause));
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title="Tạo tài khoản" placement="right" isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <AdminField value={isAdmin} disabled={isSubmitting} onChange={setIsAdmin} />
          <TextField
            label="Tên người dùng"
            autoComplete="off"
            maxLength={100}
            placeholder="Tên này in trên đơn hàng và nhật ký"
            value={name}
            error={errors.name}
            onChange={(event) => setName(event.target.value)}
          />
          <TextField
            label="Số điện thoại (dùng để đăng nhập)"
            type="tel"
            autoComplete="off"
            value={phone}
            error={errors.phone}
            onChange={(event) => setPhone(event.target.value)}
            className="tabular-nums"
          />
          <TextField
            label="Mật khẩu (ít nhất 8 ký tự)"
            type="password"
            autoComplete="new-password"
            value={password}
            error={errors.password}
            onChange={(event) => setPassword(event.target.value)}
          />
          {!isAdmin && (
            <PinField
              label="Mã PIN (4 đến 6 số, để đổi người trên máy chung)"
              value={pin}
              error={errors.pin}
              onChange={setPin}
            />
          )}
          <label className="flex cursor-pointer items-center gap-3 text-sm font-medium">
            <input
              type="checkbox"
              checked={isActive}
              onChange={(event) => setIsActive(event.target.checked)}
              className="size-4 accent-yellow-500 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-yellow-500"
            />
            Cho phép đăng nhập ngay
          </label>
          <FormError message={error} />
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
