"use client";

/**
 * ĐỔI NGƯỜI trên máy chung của quán: bấm tên, gõ PIN, xong trong khoảng 2 giây, không phải đăng xuất.
 *
 * Để làm gì: cả nhà dùng chung một máy ở quầy. Bố đi giao hàng, mẹ vào bán thì đơn phải ghi tên mẹ.
 * Giỏ hàng đang gõ không mất khi đổi người.
 */
import { useState } from "react";
import { useRouter } from "next/navigation";
import { ChevronLeft, UserRound } from "lucide-react";
import { PinField } from "@/components/auth/pin-field";
import { Button } from "@/components/ui/button";
import { FormError } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { Skeleton } from "@/components/ui/skeleton";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { getSwitchableAccounts, switchAccount } from "@/lib/auth";
import { useQuery } from "@/lib/use-query";
import { validatePin } from "@/lib/validation";
import type { SwitchableAccount } from "@/types/auth";

export function SwitchAccountDialog({ currentId, onClose }: { currentId: string; onClose: () => void }) {
  const router = useRouter();
  const showToast = useToast();
  const { data, error: loadError, reload } = useQuery("switchable-accounts", getSwitchableAccounts);
  const [target, setTarget] = useState<SwitchableAccount | null>(null);
  const [pin, setPin] = useState("");
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const accounts = data?.filter((account) => account.id !== currentId);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    if (!target) return;
    const invalid = validatePin(pin);
    if (invalid) {
      setError(invalid);
      return;
    }
    setIsSubmitting(true);
    try {
      await switchAccount(target.id, pin);
      showToast(`Đã đổi sang ${target.name}.`);
      onClose();
      // Về trang đầu: người mới có thể không được xem trang đang mở, ví dụ nhân viên đổi vào lúc chủ đang xem doanh thu
      router.push("/");
    } catch (cause) {
      setError(errorMessage(cause));
      setPin("");
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title="Đổi người" isBusy={isSubmitting} onClose={onClose}>
      {!target ? (
        <OverlayBody>
          {loadError ? (
            <div className="space-y-3">
              <FormError message={loadError} />
              <Button variant="outline" onClick={reload}>
                Thử lại
              </Button>
            </div>
          ) : !accounts ? (
            <div role="status" aria-label="Đang tải danh sách" className="grid grid-cols-2 gap-3">
              {Array.from({ length: 4 }, (_, index) => (
                <Skeleton key={index} className="h-16" />
              ))}
            </div>
          ) : accounts.length === 0 ? (
            <p className="text-sm text-zinc-600">
              Chưa có ai khác để đổi sang. Người cùng cửa hàng phải có mã PIN thì mới hiện ở đây.
            </p>
          ) : (
            <>
              <p className="text-sm text-zinc-600">Bấm tên của bạn rồi gõ mã PIN. Đơn hàng sẽ ghi tên người vừa đổi.</p>
              <ul className="grid grid-cols-2 gap-3">
                {accounts.map((account) => (
                  <li key={account.id}>
                    <button
                      type="button"
                      onClick={() => setTarget(account)}
                      className="flex min-h-16 w-full items-center gap-2.5 rounded-lg border border-zinc-200 px-3 py-2 text-left font-medium hover:border-yellow-500 hover:bg-yellow-50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
                    >
                      <UserRound className="size-5 shrink-0 text-amber-700" strokeWidth={1.75} aria-hidden />
                      <span className="min-w-0 break-words">{account.name}</span>
                    </button>
                  </li>
                ))}
              </ul>
            </>
          )}
        </OverlayBody>
      ) : (
        <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
          <OverlayBody>
            <Button
              variant="ghost"
              className="-ml-2 h-8 px-2"
              disabled={isSubmitting}
              onClick={() => {
                setTarget(null);
                setPin("");
                setError("");
              }}
            >
              <ChevronLeft className="size-4" strokeWidth={1.75} aria-hidden />
              Chọn người khác
            </Button>
            <PinField
              key={target.id}
              autoFocus
              label={`Mã PIN của ${target.name}`}
              disabled={isSubmitting}
              value={pin}
              error={error}
              onChange={(next) => {
                setPin(next);
                setError("");
              }}
            />
          </OverlayBody>
          <OverlayFooter>
            <Button type="submit" loading={isSubmitting} className="w-full">
              Đổi sang {target.name}
            </Button>
          </OverlayFooter>
        </form>
      )}
    </Overlay>
  );
}
