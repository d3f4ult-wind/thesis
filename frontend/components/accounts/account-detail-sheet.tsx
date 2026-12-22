"use client";

import { useEffect, useState } from "react";
import { CircleAlert } from "lucide-react";
import { StatusBadge } from "@/components/accounts/account-badges";
import { RolePicker } from "@/components/accounts/role-picker";
import { Button } from "@/components/ui/button";
import { FormError } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { Skeleton } from "@/components/ui/skeleton";
import { StateMessage } from "@/components/ui/state-message";
import { getAccount, updateAccountRole } from "@/lib/accounts";
import { errorMessage } from "@/lib/api";
import { getRoles, toRoleCode } from "@/lib/roles";
import { formatDateTime } from "@/lib/utils";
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
  const [roles, setRoles] = useState<number[]>([]);
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    getAccount(accountId, controller.signal)
      .then((result) => {
        if (controller.signal.aborted) return;
        setAccount(result);
        setRoles(getRoles(result.role_code));
      })
      .catch((cause: unknown) => {
        if (!controller.signal.aborted) setLoadError(errorMessage(cause));
      });
    return () => controller.abort();
  }, [accountId, attempt]);

  const isChanged = account !== null && toRoleCode(roles) !== toRoleCode(getRoles(account.role_code));

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    if (!account || !isChanged || roles.length === 0) return;
    setError("");
    setIsSubmitting(true);
    try {
      await updateAccountRole(account.id, toRoleCode(roles));
      onUpdated(account);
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
        <form onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
          <OverlayBody>
            <FormError message={error} />
            <dl className="grid grid-cols-[auto_1fr] gap-x-6 gap-y-2.5 text-sm">
              <dt className="text-zinc-600">Số điện thoại</dt>
              <dd className="font-medium tabular-nums">{account.phone}</dd>
              <dt className="text-zinc-600">Trạng thái</dt>
              <dd>
                <StatusBadge isActive={account.is_active} />
              </dd>
              <dt className="text-zinc-600">Ngày tạo</dt>
              <dd className="tabular-nums">{formatDateTime(account.created_at)}</dd>
              <dt className="text-zinc-600">Cập nhật</dt>
              <dd className="tabular-nums">{formatDateTime(account.updated_at)}</dd>
            </dl>
            <RolePicker
              value={roles}
              error={roles.length === 0 && !isSelf ? "Vui lòng chọn ít nhất một vai trò." : undefined}
              disabled={isSelf || isSubmitting}
              onChange={setRoles}
            />
            {isSelf && (
              <p className="text-sm text-zinc-600">Bạn không thể tự thay đổi vai trò của chính mình.</p>
            )}
          </OverlayBody>
          <OverlayFooter>
            <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
              Đóng
            </Button>
            {!isSelf && (
              <Button type="submit" loading={isSubmitting} disabled={!isChanged || roles.length === 0}>
                Lưu vai trò
              </Button>
            )}
          </OverlayFooter>
        </form>
      )}
    </Overlay>
  );
}
