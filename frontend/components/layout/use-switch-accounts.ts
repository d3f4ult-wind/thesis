"use client";

import { useSession } from "@/components/auth/use-session";
import { hasRole, ROLE_MANAGE, ROLE_SALE } from "@/lib/roles";
import { getSwitchAccounts } from "@/lib/shops";
import { useQuery } from "@/lib/use-query";
import type { SwitchAccount, SwitchScope } from "@/types/warehouse";

const cache = new Map<string, SwitchAccount[]>();

export function useSwitchAccounts(scope?: SwitchScope) {
  const { user } = useSession();
  const shopId = scope?.shopId;
  const key = `${user?.id}:${shopId}`;
  const query = useQuery(`switch-accounts:${key}`, async (signal) => {
    if (!shopId) return [];
    const accounts = await getSwitchAccounts(shopId, signal);
    cache.set(key, accounts);
    return accounts;
  });
  const accounts = (query.isLoading ? null : query.data) ?? cache.get(key) ?? null;
  const role = scope?.role === "SALE" ? ROLE_SALE : ROLE_MANAGE;

  return {
    accounts: accounts?.filter((account) => hasRole(account.role_code, role)) ?? null,
    error: query.error,
    reload: query.reload,
  };
}
