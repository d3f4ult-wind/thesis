"use client";

import { useState } from "react";
import { useSession } from "@/components/auth/use-session";
import { AccountPicker } from "@/components/shops/account-picker";
import { ShopAccountRow } from "@/components/shops/shop-account-row";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { FormError, TextField } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { Skeleton } from "@/components/ui/skeleton";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { DEFAULT_ROLE_CODE } from "@/lib/roles";
import { createShop, getShopAccounts, updateShopAsAdmin } from "@/lib/shops";
import { useQuery } from "@/lib/use-query";
import { validateAddress, validateName } from "@/lib/validation";
import type { Account } from "@/types/account";
import type { Shop, ShopAccountDraft } from "@/types/warehouse";

interface ShopFormSheetProps {
  shop?: Shop;
  onClose: () => void;
  onSaved: (shop: Shop) => void;
}

export function ShopFormSheet({ shop, onClose, onSaved }: ShopFormSheetProps) {
  const showToast = useToast();
  const { user } = useSession();
  const initial = useQuery<ShopAccountDraft[]>(`shop-form:${shop?.id ?? "new"}`, async (signal) =>
    shop ? getShopAccounts(shop.id, signal) : [],
  );
  const [name, setName] = useState(shop?.name ?? "");
  const [nameError, setNameError] = useState<string>();
  const [address, setAddress] = useState(shop?.address ?? "");
  const [addressError, setAddressError] = useState<string>();
  const [draft, setDraft] = useState<ShopAccountDraft[] | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const accounts = draft ?? initial.data;
  const title = shop ? "Cập nhật cửa hàng" : "Thêm cửa hàng";

  function handleToggle(account: Account) {
    if (!accounts) return;
    if (accounts.some(({ id }) => id === account.id)) {
      handleRemove(account.id);
      return;
    }
    const { id, name: accountName, phone, is_active } = account;
    const role_code = initial.data?.find((item) => item.id === id)?.role_code ?? DEFAULT_ROLE_CODE;
    setDraft([...accounts, { id, name: accountName, phone, is_active, role_code }]);
  }

  function handleRemove(id: string) {
    if (accounts) setDraft(accounts.filter((account) => account.id !== id));
  }

  function handleRole(id: string, roleCode: string) {
    if (accounts) setDraft(accounts.map((account) => (account.id === id ? { ...account, role_code: roleCode } : account)));
  }

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextError = validateName(name, "Tên cửa hàng");
    const nextAddressError = validateAddress(address);
    setNameError(nextError);
    setAddressError(nextAddressError);
    if (nextError || nextAddressError || !accounts) return;

    const body = {
      name: name.trim(),
      address: address.trim() || null,
      accounts: accounts.map(({ id, role_code }) => ({ account_id: id, role_code })),
    };
    setIsSubmitting(true);
    try {
      onSaved(await (shop ? updateShopAsAdmin(shop.id, body) : createShop(body)));
    } catch (cause) {
      showToast(errorMessage(cause), "error");
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title={title} placement="right" isBusy={isSubmitting} onClose={onClose}>
      <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
        <OverlayBody>
          <TextField
            label="Tên cửa hàng"
            autoComplete="off"
            data-autofocus
            disabled={isSubmitting}
            value={name}
            error={nameError}
            onChange={(event) => {
              setName(event.target.value);
              setNameError(undefined);
            }}
          />
          <TextField
            label="Địa chỉ (không bắt buộc)"
            autoComplete="off"
            disabled={isSubmitting}
            value={address}
            error={addressError}
            onChange={(event) => {
              setAddress(event.target.value);
              setAddressError(undefined);
            }}
          />
          {initial.error ? (
            <div className="space-y-3">
              <FormError message={initial.error} />
              <Button variant="outline" onClick={initial.reload}>
                Thử lại
              </Button>
            </div>
          ) : !accounts ? (
            <div role="status" aria-label="Đang tải tài khoản" className="space-y-2">
              {Array.from({ length: 4 }, (_, index) => (
                <Skeleton key={index} className="h-10" />
              ))}
            </div>
          ) : (
            <>
              <AccountPicker
                selectedIds={accounts.map(({ id }) => id)}
                disabled={isSubmitting}
                onToggle={handleToggle}
              />
              <section aria-label="Tài khoản trong cửa hàng" className="space-y-1.5">
                <h3 className="text-sm font-medium">
                  Tài khoản trong cửa hàng <span className="tabular-nums">({accounts.length})</span>
                </h3>
                {accounts.length === 0 ? (
                  <p className="text-sm text-zinc-600">Chưa có tài khoản nào.</p>
                ) : (
                  <ul className="divide-y divide-zinc-200">
                    {accounts.map((account) => (
                      <ShopAccountRow
                        key={account.id}
                        name={account.name}
                        phone={account.phone}
                        roleCode={account.role_code}
                        disabled={isSubmitting}
                        onRoleChange={(roleCode) => handleRole(account.id, roleCode)}
                        onRemove={() => handleRemove(account.id)}
                      >
                        {account.id === user?.id && <Badge tone="neutral">Bạn</Badge>}
                        {!account.is_active && <Badge tone="danger">Đã khóa</Badge>}
                      </ShopAccountRow>
                    ))}
                  </ul>
                )}
              </section>
            </>
          )}
        </OverlayBody>
        <OverlayFooter>
          <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" loading={isSubmitting} disabled={!accounts}>
            {shop ? "Lưu" : title}
          </Button>
        </OverlayFooter>
      </form>
    </Overlay>
  );
}
