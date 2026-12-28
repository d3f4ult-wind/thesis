"use client";

/** Chọn người làm ở cửa hàng. Không hiện quản trị viên, vì quản trị viên không được vào cửa hàng. */
import { useEffect, useState } from "react";
import Link from "next/link";
import { Search } from "lucide-react";
import { Button } from "@/components/ui/button";
import { CONTROL_CLASS } from "@/components/ui/field";
import { Skeleton } from "@/components/ui/skeleton";
import { searchAccounts } from "@/lib/accounts";
import { useQuery } from "@/lib/use-query";
import { cn } from "@/lib/utils";
import type { Account } from "@/types/account";

const SEARCH_DELAY = 300;
const RESULT_LIMIT = 20;

interface AccountPickerProps {
  selectedIds: string[];
  disabled: boolean;
  onToggle: (account: Account) => void;
}

export function AccountPicker({ selectedIds, disabled, onToggle }: AccountPickerProps) {
  const [text, setText] = useState("");
  const [keyword, setKeyword] = useState("");
  const query = useQuery(`shop-account-options:${keyword}`, (signal) =>
    searchAccounts(
      {
        keyword: keyword || undefined,
        filters: [
          { name: "is_active", type: "EQUAL", value: "true" },
          { name: "is_admin", type: "EQUAL", value: "false" },
        ],
        sort: { name: "name", direction: "ASC" },
        page_index: 1,
        page_size: RESULT_LIMIT,
      },
      signal,
    ),
  );
  const { data } = query;

  useEffect(() => {
    const timer = window.setTimeout(() => setKeyword(text.trim()), SEARCH_DELAY);
    return () => window.clearTimeout(timer);
  }, [text]);

  return (
    <fieldset disabled={disabled} className="space-y-1.5">
      <legend className="text-sm font-medium">Chọn người làm ở cửa hàng</legend>
      <p className="text-sm text-zinc-600">Chọn được nhiều người. Mỗi người chọn vai trò chủ hay nhân viên ở dưới.</p>
      <div className="overflow-hidden rounded-lg border border-zinc-200">
        <div className="relative border-b border-zinc-200 p-2">
          <Search
            className="pointer-events-none absolute left-5 top-1/2 size-4 -translate-y-1/2 text-zinc-400"
            strokeWidth={1.75}
            aria-hidden
          />
          <input
            type="search"
            aria-label="Tìm theo tên hoặc số điện thoại"
            placeholder="Tìm tên, số điện thoại"
            value={text}
            onChange={(event) => setText(event.target.value)}
            onKeyDown={(event) => {
              if (event.key === "Enter") event.preventDefault();
            }}
            className={cn(CONTROL_CLASS, "w-full pl-9")}
          />
        </div>
        <div aria-busy={query.isLoading} className="h-56 overflow-y-auto">
          {query.error ? (
            <div role="alert" className="space-y-3 p-4 text-sm text-rose-700">
              <p>{query.error}</p>
              <Button variant="outline" onClick={query.reload}>
                Thử lại
              </Button>
            </div>
          ) : !data ? (
            <div role="status" aria-label="Đang tải tài khoản" className="space-y-2 p-3">
              {Array.from({ length: 4 }, (_, index) => (
                <Skeleton key={index} className="h-9" />
              ))}
            </div>
          ) : data.items.length === 0 ? (
            <div className="space-y-1 p-4 text-sm text-zinc-600">
              <p>{keyword ? "Không có tài khoản phù hợp." : "Chưa có tài khoản người bán nào."}</p>
              <Link href="/admin/accounts" className="font-medium text-amber-700 hover:underline">
                Đến màn Tài khoản
              </Link>
            </div>
          ) : (
            <div className={cn(query.isLoading && "opacity-50")}>
              {data.items.map((account) => (
                <label
                  key={account.id}
                  className={cn(
                    "flex cursor-pointer items-center gap-3 px-4 py-2.5 text-sm",
                    selectedIds.includes(account.id) ? "bg-yellow-50 font-medium" : "hover:bg-zinc-50",
                  )}
                >
                  <input
                    type="checkbox"
                    checked={selectedIds.includes(account.id)}
                    onChange={() => onToggle(account)}
                    className="size-4 accent-yellow-500 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-yellow-500"
                  />
                  <span className="min-w-0 flex-1 break-words">{account.name}</span>
                  <span className="shrink-0 tabular-nums text-zinc-600">{account.phone}</span>
                </label>
              ))}
              {data.total_items > data.items.length && (
                <p className="border-t border-zinc-200 px-4 py-2.5 text-sm text-zinc-600">
                  Còn {data.total_items - data.items.length} tài khoản khác, gõ tên hoặc số điện thoại để tìm.
                </p>
              )}
            </div>
          )}
        </div>
      </div>
    </fieldset>
  );
}
