"use client";

import { useState } from "react";
import { RolePicker } from "@/components/accounts/role-picker";
import { Button } from "@/components/ui/button";
import { FormError, TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { createAccount } from "@/lib/accounts";
import { errorMessage } from "@/lib/api";
import { toRoleCode } from "@/lib/roles";
import { validatePassword, validatePhone } from "@/lib/validation";
import type { Account } from "@/types/account";

interface CreateAccountSheetProps {
  onClose: () => void;
  onCreated: (account: Account) => void;
}

export function CreateAccountSheet({ onClose, onCreated }: CreateAccountSheetProps) {
  const [phone, setPhone] = useState("");
  const [password, setPassword] = useState("");
  const [roles, setRoles] = useState<number[]>([]);
  const [isActive, setIsActive] = useState(true);
  const [errors, setErrors] = useState<{ phone?: string; password?: string; roles?: string }>({});
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextErrors = {
      phone: validatePhone(phone),
      password: validatePassword(password),
      roles: roles.length > 0 ? undefined : "Vui lòng chọn ít nhất một vai trò.",
    };
    setErrors(nextErrors);
    setError("");
    if (nextErrors.phone || nextErrors.password || nextErrors.roles) return;

    setIsSubmitting(true);
    try {
      onCreated(
        await createAccount({
          phone: phone.trim(),
          password,
          role_code: toRoleCode(roles),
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
          <FormError message={error} />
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
          <RolePicker value={roles} error={errors.roles} disabled={isSubmitting} onChange={setRoles} />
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
