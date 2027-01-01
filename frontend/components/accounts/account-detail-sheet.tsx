"use client";

import { useEffect, useState } from "react";
import { CircleAlert } from "lucide-react";
import { StatusBadge } from "@/components/accounts/account-badges";
import { AdminField } from "@/components/accounts/admin-field";
import { Button } from "@/components/ui/button";
import { TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { Skeleton } from "@/components/ui/skeleton";
import { StateMessage } from "@/components/ui/state-message";
import { useToast } from "@/components/ui/toast";
import { getAccount, updateAccount } from "@/lib/accounts";
import { errorMessage } from "@/lib/api";
import { formatDateTime } from "@/lib/utils";
import { validateName, validatePassword, validatePhone } from "@/lib/validation";
import type { Account } from "@/types/account";

interface AccountDetailSheetProps {
  accountId: string;
  isSelf: boolean;
  onClose: () => void;
  onUpdated: (account: Account) => void;
}

export function AccountDetailSheet({ accountId, isSelf, onClose, onUpdated }: AccountDetailSheetProps) {
  const showToast = useToast();
  const [account, setAccount] = useState<Account | null>(null);
  const [loadError, setLoadError] = useState("");
  const [attempt, setAttempt] = useState(0);
  const [name, setName] = useState("");
  const [phone, setPhone] = useState("");
  const [password, setPassword] = useState("");
  const [isAdmin, setIsAdmin] = useState(false);
  const [errors, setErrors] = useState<{ name?: string; phone?: string; password?: string }>({});
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    getAccount(accountId, controller.signal)
      .then((result) => {
        if (controller.signal.aborted) return;
        setAccount(result);
        setName(result.name);
        setPhone(result.phone);
        setIsAdmin(result.is_admin);
      })
      .catch((cause: unknown) => {
        if (!controller.signal.aborted) setLoadError(errorMessage(cause));
      });
    return () => controller.abort();
  }, [accountId, attempt]);

  const isChanged =
    account !== null &&
    (isAdmin !== account.is_admin ||
      name.trim() !== account.name ||
      phone.trim() !== account.phone ||
      password !== "");

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    if (!account || !isChanged) return;
    const nextErrors = {
      name: validateName(name, "Tên"),
      phone: phone.trim() === account.phone ? undefined : validatePhone(phone),
      password: password ? validatePassword(password) : undefined,
    };
    setErrors(nextErrors);
    if (nextErrors.name || nextErrors.phone || nextErrors.password) return;
    setIsSubmitting(true);
    try {
      onUpdated(
        await updateAccount(account.id, {
          name: name.trim(),
          phone: phone.trim(),
          password: password || null,
          is_admin: isAdmin,
        }),
      );
    } catch (cause) {
      showToast(errorMessage(cause), "error");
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
              label="Tên"
              autoComplete="off"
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
            <AdminField value={isAdmin} disabled={isSelf || isSubmitting} onChange={setIsAdmin} />
            {isSelf && (
              <p className="text-sm text-zinc-600">Bạn không thể tự thay đổi quyền quản trị của chính mình.</p>
            )}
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
