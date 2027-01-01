"use client";

import { Skeleton } from "@/components/ui/skeleton";
import type { SwitchAccount } from "@/types/warehouse";

interface SwitchAccountListProps {
  accounts: SwitchAccount[] | null;
  error: string;
  onReload: () => void;
  onSelect: (account: SwitchAccount) => void;
}

export function SwitchAccountList({ accounts, error, onReload, onSelect }: SwitchAccountListProps) {
  return (
    <section aria-label="Chuyển tài khoản" className="border-b border-zinc-200 p-1.5">
      <h2 className="px-2.5 py-1.5 text-xs font-medium text-zinc-600">Chuyển tài khoản</h2>
      {!accounts && error ? (
        <div role="alert" className="px-2.5 py-1.5 text-sm text-rose-700">
          <p>{error}</p>
          <button type="button" onClick={onReload} className="mt-1 font-medium underline">
            Thử lại
          </button>
        </div>
      ) : !accounts ? (
        <div role="status" aria-label="Đang tải tài khoản" className="space-y-1.5 px-2.5 py-1.5">
          <Skeleton className="h-9" />
          <Skeleton className="h-9" />
        </div>
      ) : accounts.length === 0 ? (
        <p className="px-2.5 py-1.5 text-sm text-zinc-600">Không có tài khoản khác.</p>
      ) : (
        <ul className="max-h-64 overflow-y-auto">
          {accounts.map((account) => (
            <li key={account.id}>
              <button
                type="button"
                onClick={() => onSelect(account)}
                className="block w-full rounded-lg px-2.5 py-1.5 text-left hover:bg-yellow-50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-yellow-500"
              >
                <span className="block truncate text-[13px] font-medium leading-tight">{account.name}</span>
                <span className="block text-[10px] leading-tight tabular-nums text-zinc-500">{account.phone}</span>
              </button>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
