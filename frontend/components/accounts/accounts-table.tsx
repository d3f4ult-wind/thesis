"use client";

/** Bảng tài khoản. Không khóa hay xóa được tài khoản của chính mình, để lúc nào cũng còn quản trị viên vào được. */
import { ArrowDown, ArrowUp, ChevronsUpDown, Lock, LockOpen, SquarePen, Trash2 } from "lucide-react";
import { AdminBadge, StatusBadge } from "@/components/accounts/account-badges";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { TABLE_CLASS } from "@/components/ui/table";
import { cn, formatDateTime } from "@/lib/utils";
import type { Account, AccountField } from "@/types/account";
import type { SortItem } from "@/types/paging";

const COLUMNS: { field: AccountField; label: string; isSortable: boolean; className?: string }[] = [
  { field: "name", label: "Tên", isSortable: true },
  { field: "phone", label: "Số điện thoại", isSortable: true, className: "hidden sm:table-cell" },
  { field: "is_admin", label: "Loại tài khoản", isSortable: true, className: "hidden sm:table-cell" },
  { field: "is_active", label: "Trạng thái", isSortable: true, className: "hidden sm:table-cell" },
  { field: "created_at", label: "Ngày tạo", isSortable: true, className: "hidden md:table-cell" },
  { field: "updated_at", label: "Cập nhật", isSortable: true, className: "hidden xl:table-cell" },
];

const HEAD_CLASS = "sticky top-0 z-10 border-b border-zinc-200 bg-zinc-50 px-3 py-2.5 font-medium text-zinc-600";
const CELL_CLASS = "border-b border-zinc-200 px-3 py-2.5";

interface AccountsTableProps {
  accounts: Account[] | null;
  currentUserId: string;
  isLoading: boolean;
  sort: SortItem<AccountField>;
  onSort: (field: AccountField) => void;
  onEdit: (account: Account) => void;
  onToggleActive: (account: Account) => void;
  onDelete: (account: Account) => void;
}

export function AccountsTable({
  accounts,
  currentUserId,
  isLoading,
  sort,
  onSort,
  onEdit,
  onToggleActive,
  onDelete,
}: AccountsTableProps) {
  return (
    <table aria-busy={isLoading} className={TABLE_CLASS}>
      <thead>
        <tr>
          {COLUMNS.map(({ field, label, isSortable, className }) => {
            const isSorted = sort.name === field;
            const Icon = !isSorted ? ChevronsUpDown : sort.direction === "ASC" ? ArrowUp : ArrowDown;
            return (
              <th
                key={field}
                scope="col"
                aria-sort={isSorted ? (sort.direction === "ASC" ? "ascending" : "descending") : undefined}
                className={cn(HEAD_CLASS, className)}
              >
                {isSortable ? (
                  <button
                    type="button"
                    onClick={() => onSort(field)}
                    className="inline-flex items-center gap-1 whitespace-nowrap rounded hover:text-zinc-900 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
                  >
                    {label}
                    <Icon className={cn("size-3.5", isSorted && "text-amber-700")} strokeWidth={1.75} aria-hidden />
                  </button>
                ) : (
                  label
                )}
              </th>
            );
          })}
          <th scope="col" className={cn(HEAD_CLASS, "text-right")}>
            Thao tác
          </th>
        </tr>
      </thead>
      <tbody className={cn(accounts && isLoading && "opacity-50")}>
        {accounts === null
          ? Array.from({ length: 8 }, (_, index) => (
              <tr key={index}>
                {COLUMNS.map(({ field, className }) => (
                  <td key={field} className={cn(CELL_CLASS, className)}>
                    <Skeleton className="my-2 h-5 w-24" />
                  </td>
                ))}
                <td className={CELL_CLASS}>
                  <Skeleton className="ml-auto h-5 w-20" />
                </td>
              </tr>
            ))
          : accounts.map((account) => {
              const isSelf = account.id === currentUserId;
              const ToggleIcon = account.is_active ? Lock : LockOpen;
              const toggleLabel = account.is_active ? "Khóa" : "Mở khóa";
              return (
                <tr key={account.id} className="hover:bg-zinc-50">
                  <td className={cn(CELL_CLASS, "font-medium")}>
                    <span className="break-words">{account.name}</span> {isSelf && <Badge tone="neutral">Bạn</Badge>}{" "}
                    {!account.is_admin && !account.has_pin && <Badge tone="warning">Chưa có PIN</Badge>}
                    <div className="mt-1.5 space-y-1 font-normal sm:hidden">
                      <div className="tabular-nums text-zinc-600">{account.phone}</div>
                      <StatusBadge isActive={account.is_active} /> <AdminBadge isAdmin={account.is_admin} />
                    </div>
                  </td>
                  <td className={cn(CELL_CLASS, "hidden whitespace-nowrap tabular-nums sm:table-cell")}>
                    {account.phone}
                  </td>
                  <td className={cn(CELL_CLASS, "hidden sm:table-cell")}>
                    <AdminBadge isAdmin={account.is_admin} />
                  </td>
                  <td className={cn(CELL_CLASS, "hidden sm:table-cell")}>
                    <StatusBadge isActive={account.is_active} />
                  </td>
                  <td className={cn(CELL_CLASS, "hidden whitespace-nowrap tabular-nums text-zinc-600 md:table-cell")}>
                    {formatDateTime(account.created_at)}
                  </td>
                  <td className={cn(CELL_CLASS, "hidden whitespace-nowrap tabular-nums text-zinc-600 xl:table-cell")}>
                    {formatDateTime(account.updated_at)}
                  </td>
                  <td className={cn(CELL_CLASS, "whitespace-nowrap text-right")}>
                    <Button
                      variant="ghost"
                      size="icon"
                      title="Sửa tài khoản"
                      aria-label={`Sửa tài khoản ${account.name}`}
                      onClick={() => onEdit(account)}
                    >
                      <SquarePen className="size-4" strokeWidth={1.75} aria-hidden />
                    </Button>
                    <Button
                      variant="ghost"
                      size="icon"
                      disabled={isSelf}
                      title={isSelf ? "Không thể khóa tài khoản của chính mình" : toggleLabel}
                      aria-label={`${toggleLabel} tài khoản ${account.name}`}
                      onClick={() => onToggleActive(account)}
                    >
                      <ToggleIcon className="size-4" strokeWidth={1.75} aria-hidden />
                    </Button>
                    <Button
                      variant="ghost"
                      size="icon"
                      disabled={isSelf}
                      title={isSelf ? "Không thể xóa tài khoản của chính mình" : "Xóa"}
                      aria-label={`Xóa tài khoản ${account.name}`}
                      className="hover:bg-rose-50 hover:text-rose-700"
                      onClick={() => onDelete(account)}
                    >
                      <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
                    </Button>
                  </td>
                </tr>
              );
            })}
      </tbody>
    </table>
  );
}
