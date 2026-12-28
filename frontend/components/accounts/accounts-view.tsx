"use client";

/** TRANG TÀI KHOẢN của quản trị viên: tạo, sửa, khóa, mở khóa, xóa tài khoản tạo nhầm. */
import { useEffect, useState } from "react";
import { CircleAlert, Plus, SearchX, UsersRound } from "lucide-react";
import { AccountDetailSheet } from "@/components/accounts/account-detail-sheet";
import { AccountFilters, type FilterValues } from "@/components/accounts/account-filters";
import { AccountsTable } from "@/components/accounts/accounts-table";
import { CreateAccountSheet } from "@/components/accounts/create-account-sheet";
import { useAccounts, type AccountQuery } from "@/components/accounts/use-accounts";
import { useSession } from "@/components/auth/use-session";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { Pagination } from "@/components/ui/pagination";
import { StateMessage } from "@/components/ui/state-message";
import { useToast } from "@/components/ui/toast";
import { deleteAccount, updateAccountActive } from "@/lib/accounts";
import type { Account, AccountField } from "@/types/account";

const EMPTY_FILTERS = { keyword: "", isAdmin: "", status: "", fromDate: "", toDate: "" };
const INITIAL_QUERY: AccountQuery = {
  ...EMPTY_FILTERS,
  sort: { name: "created_at", direction: "DESC" },
  pageIndex: 1,
  pageSize: 20,
};
const SEARCH_DELAY = 300;

type OpenPanel =
  | { type: "create" }
  | { type: "detail"; account: Account }
  | { type: "active"; account: Account }
  | { type: "delete"; account: Account };

export function AccountsView() {
  const { user } = useSession();
  const showToast = useToast();
  const [query, setQuery] = useState(INITIAL_QUERY);
  const [keyword, setKeyword] = useState("");
  const [panel, setPanel] = useState<OpenPanel | null>(null);
  const { data, error, isLoading, reload } = useAccounts(query);

  useEffect(() => {
    const timer = window.setTimeout(() => {
      const next = keyword.trim();
      setQuery((current) => (current.keyword === next ? current : { ...current, keyword: next, pageIndex: 1 }));
    }, SEARCH_DELAY);
    return () => window.clearTimeout(timer);
  }, [keyword]);

  const hasFilters = Boolean(
    keyword.trim() || query.keyword || query.isAdmin || query.status || query.fromDate || query.toDate,
  );

  function closePanel() {
    setPanel(null);
  }

  function finish(message: string) {
    setPanel(null);
    showToast(message);
    reload();
  }

  function handleFilter(values: Partial<FilterValues>) {
    setQuery((current) => ({ ...current, ...values, pageIndex: 1 }));
  }

  function handleReset() {
    setKeyword("");
    setQuery((current) => ({ ...current, ...EMPTY_FILTERS, pageIndex: 1 }));
  }

  function handleSort(field: AccountField) {
    setQuery((current) => ({
      ...current,
      pageIndex: 1,
      sort: {
        name: field,
        direction: current.sort.name === field && current.sort.direction === "ASC" ? "DESC" : "ASC",
      },
    }));
  }

  async function handleToggleActive(account: Account) {
    await updateAccountActive(account.id, !account.is_active);
    finish(`Đã ${account.is_active ? "khóa" : "mở khóa"} tài khoản ${account.name}.`);
  }

  async function handleDelete(account: Account) {
    await deleteAccount(account.id);
    if (data?.items.length === 1 && query.pageIndex > 1) {
      setQuery((current) => ({ ...current, pageIndex: current.pageIndex - 1 }));
    }
    finish(`Đã xóa tài khoản ${account.name}.`);
  }

  const createButton = (
    <Button onClick={() => setPanel({ type: "create" })}>
      <Plus className="size-4" strokeWidth={1.75} aria-hidden />
      Tạo tài khoản
    </Button>
  );

  const isPastEnd = data !== null && data.items.length === 0 && data.total_items > 0;

  return (
    <div className="flex min-h-full flex-col gap-4 lg:h-full">
      <div className="flex shrink-0 items-center justify-between gap-3">
        <h1 className="text-xl font-semibold">Tài khoản</h1>
        {createButton}
      </div>

      <section
        aria-label="Danh sách tài khoản"
        className="flex min-h-0 flex-col overflow-hidden rounded-xl border border-zinc-200 bg-white shadow-xs"
      >
        <AccountFilters
          keyword={keyword}
          values={query}
          hasFilters={hasFilters}
          onKeywordChange={setKeyword}
          onChange={handleFilter}
          onReset={handleReset}
        />
        {error ? (
          <StateMessage
            icon={CircleAlert}
            title="Không tải được danh sách"
            description={error}
            action={<Button onClick={reload}>Thử lại</Button>}
          />
        ) : data?.items.length === 0 && !isLoading ? (
          isPastEnd ? (
            <StateMessage
              icon={SearchX}
              title="Trang này không còn dữ liệu"
              description="Danh sách đã thay đổi từ lần tải trước."
              action={<Button onClick={() => setQuery((current) => ({ ...current, pageIndex: 1 }))}>Về trang đầu</Button>}
            />
          ) : hasFilters ? (
            <StateMessage
              icon={SearchX}
              title="Không có tài khoản phù hợp"
              description="Thử đổi từ khóa hoặc bỏ bớt điều kiện lọc."
              action={<Button onClick={handleReset}>Xóa bộ lọc</Button>}
            />
          ) : (
            <StateMessage
              icon={UsersRound}
              title="Chưa có tài khoản nào"
              description="Tạo tài khoản đầu tiên cho chủ quán."
              action={createButton}
            />
          )
        ) : (
          <>
            <div className="min-h-0 flex-1 overflow-auto">
              <AccountsTable
                accounts={data?.items ?? null}
                currentUserId={user?.id ?? ""}
                isLoading={isLoading}
                sort={query.sort}
                onSort={handleSort}
                onEdit={(account) => setPanel({ type: "detail", account })}
                onToggleActive={(account) => setPanel({ type: "active", account })}
                onDelete={(account) => setPanel({ type: "delete", account })}
              />
            </div>
            {data && (
              <Pagination
                pageIndex={query.pageIndex}
                pageSize={query.pageSize}
                totalItems={data.total_items}
                onPageChange={(pageIndex) => setQuery((current) => ({ ...current, pageIndex }))}
                onPageSizeChange={(pageSize) => setQuery((current) => ({ ...current, pageSize, pageIndex: 1 }))}
              />
            )}
          </>
        )}
      </section>

      {panel?.type === "create" && (
        <CreateAccountSheet
          onClose={closePanel}
          onCreated={(account) => finish(`Đã tạo tài khoản ${account.name}.`)}
        />
      )}
      {panel?.type === "detail" && (
        <AccountDetailSheet
          accountId={panel.account.id}
          isSelf={panel.account.id === user?.id}
          onClose={closePanel}
          onUpdated={(account) => finish(`Đã cập nhật tài khoản ${account.name}.`)}
        />
      )}
      {panel?.type === "active" && (
        <ConfirmDialog
          title={panel.account.is_active ? "Khóa tài khoản" : "Mở khóa tài khoản"}
          description={
            panel.account.is_active
              ? `${panel.account.name} (${panel.account.phone}) bị đăng xuất ngay khỏi mọi máy và không đăng nhập lại được. Đơn hàng người này đã bán vẫn giữ nguyên.`
              : `${panel.account.name} (${panel.account.phone}) sẽ đăng nhập lại được.`
          }
          confirmLabel={panel.account.is_active ? "Khóa tài khoản" : "Mở khóa"}
          isDangerous={panel.account.is_active}
          onConfirm={() => handleToggleActive(panel.account)}
          onClose={closePanel}
        />
      )}
      {panel?.type === "delete" && (
        <ConfirmDialog
          title="Xóa tài khoản"
          description={`Xóa vĩnh viễn tài khoản ${panel.account.name} (${panel.account.phone})? Chỉ xóa được tài khoản tạo nhầm. Tài khoản đã bán hàng hoặc đã có trong nhật ký thì khóa lại thay vì xóa.`}
          confirmLabel="Xóa tài khoản"
          isDangerous
          onConfirm={() => handleDelete(panel.account)}
          onClose={closePanel}
        />
      )}
    </div>
  );
}
