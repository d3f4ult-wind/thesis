"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { Search } from "lucide-react";
import { Button } from "@/components/ui/button";
import { CONTROL_CLASS } from "@/components/ui/field";
import { Skeleton } from "@/components/ui/skeleton";
import { searchAccounts } from "@/lib/accounts";
import { ROLE_MANAGE, roleCodesWith } from "@/lib/roles";
import { useQuery } from "@/lib/use-query";
import { cn } from "@/lib/utils";
import type { Account } from "@/types/account";

const SEARCH_DELAY = 300;
const RESULT_LIMIT = 20;

interface OwnerPickerProps {
  value: Account | null;
  error?: string;
  disabled: boolean;
  onChange: (account: Account) => void;
}

export function OwnerPicker({ value, error, disabled, onChange }: OwnerPickerProps) {
  const [text, setText] = useState("");
  const [keyword, setKeyword] = useState("");
  const query = useQuery(`owners:${keyword}`, (signal) =>
    searchAccounts(
      {
        keyword: keyword || undefined,
        filters: [
          { name: "role_code", type: "IN", values: roleCodesWith(ROLE_MANAGE) },
          { name: "is_active", type: "EQUAL", value: "true" },
        ],
        sort: { name: "phone", direction: "ASC" },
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
      <legend className="text-sm font-medium">Chủ cửa hàng</legend>
      <p className="text-sm text-zinc-600">
        {value ? (
          <>
            Đã chọn <span className="font-medium tabular-nums text-zinc-900">{value.phone}</span>
          </>
        ) : (
          "Chọn một tài khoản đang hoạt động có vai trò Quản lý."
        )}
      </p>
      <div className={cn("overflow-hidden rounded-lg border", error ? "border-rose-400" : "border-zinc-200")}>
        <div className="relative border-b border-zinc-200 p-2">
          <Search
            className="pointer-events-none absolute left-5 top-1/2 size-4 -translate-y-1/2 text-zinc-400"
            strokeWidth={1.75}
            aria-hidden
          />
          <input
            type="search"
            aria-label="Tìm chủ cửa hàng theo số điện thoại"
            placeholder="Tìm số điện thoại"
            value={text}
            onChange={(event) => setText(event.target.value)}
            onKeyDown={(event) => {
              if (event.key === "Enter") event.preventDefault();
            }}
            className={cn(CONTROL_CLASS, "w-full pl-9 tabular-nums")}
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
              <p>{keyword ? "Không có tài khoản quản lý phù hợp." : "Chưa có tài khoản nào có vai trò Quản lý."}</p>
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
                    "flex cursor-pointer items-center gap-3 px-4 py-2.5 text-sm tabular-nums",
                    account.id === value?.id ? "bg-yellow-50 font-medium" : "hover:bg-zinc-50",
                  )}
                >
                  <input
                    type="radio"
                    name="owner"
                    checked={account.id === value?.id}
                    onChange={() => onChange(account)}
                    className="size-4 accent-yellow-500 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-yellow-500"
                  />
                  {account.phone}
                </label>
              ))}
              {data.total_items > data.items.length && (
                <p className="border-t border-zinc-200 px-4 py-2.5 text-sm text-zinc-600">
                  Còn {data.total_items - data.items.length} tài khoản khác, nhập số điện thoại để tìm.
                </p>
              )}
            </div>
          )}
        </div>
      </div>
      {error && (
        <p role="alert" className="text-sm text-rose-700">
          {error}
        </p>
      )}
    </fieldset>
  );
}
