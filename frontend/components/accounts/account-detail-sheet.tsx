"use client";

/**
 * Sửa tài khoản: tên, số điện thoại, đặt lại mật khẩu và mã PIN cho người quên.
 * Đặt lại mật khẩu hoặc PIN xong thì người đó bị đăng xuất khỏi mọi máy.
 */
import { useEffect, useState } from "react";
import { CircleAlert } from "lucide-react";
import { AdminBadge, StatusBadge } from "@/components/accounts/account-badges";
import { PinField } from "@/components/auth/pin-field";
import { Button } from "@/components/ui/button";
import { FormError, TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { Skeleton } from "@/components/ui/skeleton";
import { StateMessage } from "@/components/ui/state-message";
import { getAccount, updateAccount } from "@/lib/accounts";
import { errorMessage } from "@/lib/api";
import { formatDateTime } from "@/lib/utils";
import { validateName, validatePassword, validatePhone, validatePin } from "@/lib/validation";
import type { Account } from "@/types/account";

interface AccountDetailSheetProps {
  accountId: string;
  isSelf: boolean;
  onClose: () => void;
  onUpdated: (account: Account) => void;
}

export function AccountDetailSheet({ accountId, isSelf, onClose, onUpdated }: AccountDetailSheetProps) {
  const [account, setAccount] = useState<Account | null>(null);
  const [loadError, setLoadError] = useState("");
  const [attempt, setAttempt] = useState(0);
  const [name, setName] = useState("");
  const [phone, setPhone] = useState("");
  const [password, setPassword] = useState("");
  const [pin, setPin] = useState("");
  const [errors, setErrors] = useState<{ name?: string; phone?: string; password?: string; pin?: string }>({});
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    getAccount(accountId, controller.signal)
      .then((result) => {
        if (controller.signal.aborted) return;
        setAccount(result);
        setName(result.name);
        setPhone(result.phone);
      })
      .catch((cause: unknown) => {
        if (!controller.signal.aborted) setLoadError(errorMessage(cause));
      });
    return () => controller.abort();
  }, [accountId, attempt]);

  const isChanged =
    account !== null &&
    (name.trim() !== account.name || phone.trim() !== account.phone || password !== "" || pin !== "");

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    if (!account || !isChanged) return;
    const nextErrors = {
      name: validateName(name, "Tên", 100),
      phone: phone.trim() === account.phone ? undefined : validatePhone(phone),
      password: password ? validatePassword(password) : undefined,
      pin: pin ? validatePin(pin) : undefined,
    };
    setErrors(nextErrors);
    setError("");
    if (Object.values(nextErrors).some(Boolean)) return;
    setIsSubmitting(true);
    try {
      onUpdated(
        await updateAccount(account.id, {
          name: name.trim(),
          phone: phone.trim(),
          password: password || null,
          pin: pin || null,
        }),
      );
    } catch (cause) {
      setError(errorMessage(cause));
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title="Chi tiết tài khoản" placement="right" isBusy={isSubmitting} onClose={onClose}>
      {loadError ? (
        <StateMessage
          icon={CircleAlert}
          title="Không tải được tài khoản"
          description={loadError}
          action={
            <Button
              onClick={() => {
                setLoadError("");
                setAttempt((value) => value + 1);
              }}
            >
              Thử lại
            </Button>
          }
        />
      ) : !account ? (
        <div role="status" aria-label="Đang tải" className="space-y-4 p-5">
          <Skeleton className="h-24" />
          <Skeleton className="h-16" />
          <Skeleton className="h-16" />
          <Skeleton className="h-16" />
        </div>
      ) : (
        <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
          <OverlayBody>
            <dl className="grid grid-cols-[auto_1fr] gap-x-6 gap-y-2.5 text-sm">
              <dt className="text-zinc-600">Loại tài khoản</dt>
              <dd>
                <AdminBadge isAdmin={account.is_admin} />
              </dd>
              <dt className="text-zinc-600">Trạng thái</dt>
              <dd>
                <StatusBadge isActive={account.is_active} />
              </dd>
              <dt className="text-zinc-600">Ngày tạo</dt>
              <dd className="tabular-nums">{formatDateTime(account.created_at)}</dd>
              <dt className="text-zinc-600">Cập nhật</dt>
              <dd className="tabular-nums">{formatDateTime(account.updated_at)}</dd>
            </dl>
            <TextField
              label="Tên người dùng"
              autoComplete="off"
              maxLength={100}
              disabled={isSubmitting}
              value={name}
              error={errors.name}
              onChange={(event) => setName(event.target.value)}
            />
            <TextField
              label="Số điện thoại"
              type="tel"
              autoComplete="off"
              disabled={isSubmitting}
              value={phone}
              error={errors.phone}
              onChange={(event) => setPhone(event.target.value)}
              className="tabular-nums"
            />
            {!isSelf && (
              <TextField
                label="Mật khẩu mới (bỏ trống nếu không đổi)"
                type="password"
                autoComplete="new-password"
                disabled={isSubmitting}
                value={password}
                error={errors.password}
                onChange={(event) => setPassword(event.target.value)}
              />
            )}
            {!account.is_admin && (
              <PinField
                label={account.has_pin ? "Mã PIN mới (bỏ trống nếu không đổi)" : "Đặt mã PIN (người này chưa có)"}
                disabled={isSubmitting}
                value={pin}
                error={errors.pin}
                onChange={setPin}
              />
            )}
            {(password || pin) && (
              <p className="text-sm text-amber-800">
                Lưu xong {account.name} sẽ bị đăng xuất khỏi mọi máy, phải đăng nhập lại bằng mật khẩu.
              </p>
            )}
            {isSelf && (
              <p className="text-sm text-zinc-600">Đổi mật khẩu của chính mình thì bấm vào tên ở góc trên bên phải.</p>
            )}
            <FormError message={error} />
          </OverlayBody>
          <OverlayFooter>
            <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
              Đóng
            </Button>
            <Button type="submit" loading={isSubmitting} disabled={!isChanged}>
              Lưu
            </Button>
          </OverlayFooter>
        </form>
      )}
    </Overlay>
  );
}
