"use client";

/** Tải danh sách tài khoản theo ô tìm, bộ lọc và cách sắp xếp đang chọn. */
import { useCallback, useEffect, useState } from "react";
import { searchAccounts } from "@/lib/accounts";
import { errorMessage } from "@/lib/api";
import type { Account, AccountField } from "@/types/account";
import type { FilterItem, PagedResponse, SortItem, TableFilterRequest } from "@/types/paging";

export interface AccountQuery {
  keyword: string;
  isAdmin: string;
  status: string;
  fromDate: string;
  toDate: string;
  sort: SortItem<AccountField>;
  pageIndex: number;
  pageSize: number;
}

interface Result {
  key: string;
  data: PagedResponse<Account> | null;
  error: string;
}

function toRequest(query: AccountQuery): TableFilterRequest<AccountField> {
  const filters: FilterItem<AccountField>[] = [];
  if (query.isAdmin) filters.push({ name: "is_admin", type: "EQUAL", value: query.isAdmin });
  if (query.status) filters.push({ name: "is_active", type: "EQUAL", value: query.status });
  return {
    keyword: query.keyword || undefined,
    from_date: query.fromDate || undefined,
    to_date: query.toDate || undefined,
    filters,
    sort: query.sort,
    page_index: query.pageIndex,
    page_size: query.pageSize,
  };
}

export function useAccounts(query: AccountQuery) {
  const [version, setVersion] = useState(0);
  const [result, setResult] = useState<Result>({ key: "", data: null, error: "" });
  const body = JSON.stringify(toRequest(query));
  const key = `${version}:${body}`;

  useEffect(() => {
    const controller = new AbortController();
    searchAccounts(JSON.parse(body) as TableFilterRequest<AccountField>, controller.signal)
      .then((data) => {
        if (!controller.signal.aborted) setResult({ key, data, error: "" });
      })
      .catch((cause: unknown) => {
        if (!controller.signal.aborted) setResult({ key, data: null, error: errorMessage(cause) });
      });
    return () => controller.abort();
  }, [key, body]);

  const reload = useCallback(() => setVersion((value) => value + 1), []);

  return { data: result.data, error: result.key === key ? result.error : "", isLoading: result.key !== key, reload };
}
