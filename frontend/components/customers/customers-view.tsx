"use client";

import { useState } from "react";
import Link from "next/link";
import { Eye, Pencil, Plus, Trash2, Users } from "lucide-react";
import { CustomerDialog } from "@/components/customers/customer-dialog";
import { useShop } from "@/components/shops/shop-context";
import { CELL_CLASS, StockPanel, type StockColumn } from "@/components/stock/stock-panel";
import { useStockQuery } from "@/components/stock/use-stock-query";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { useToast } from "@/components/ui/toast";
import { deleteCustomers, searchCustomers } from "@/lib/customers";
import { useQuery } from "@/lib/use-query";
import { cn, formatDateTime } from "@/lib/utils";
import type { Customer } from "@/types/customer";

const COLUMNS: StockColumn[] = [
  { label: "Mã khách" },
  { label: "Tên khách hàng" },
  { label: "Số điện thoại" },
  { label: "Ngày tạo" },
  { label: "Thao tác", className: "text-right" },
];

export function CustomersView() {
  const { shop } = useShop();
  const showToast = useToast();
  const query = useStockQuery();
  const [selection, setSelection] = useState<{ scope: string; ids: string[] }>({ scope: "", ids: [] });
  const [editing, setEditing] = useState<Customer | "new" | null>(null);
  const [deleting, setDeleting] = useState<Customer[] | null>(null);

  const body = { ...query.paging, filters: [] };
  const scope = `customers:${shop.id}:${JSON.stringify(body)}`;
  const result = useQuery(scope, (signal) => searchCustomers(shop.id, body, signal));

  const customers = result.data?.items ?? [];
  const selected = customers.filter((customer) => selection.scope === scope && selection.ids.includes(customer.id));
  const selectedIds = selected.map((customer) => customer.id);
  const isAllSelected = customers.length > 0 && selected.length === customers.length;

  async function handleDelete() {
    if (!deleting) return;
    await deleteCustomers(
      shop.id,
      deleting.map((customer) => customer.id),
    );
    setDeleting(null);
    setSelection({ scope: "", ids: [] });
    showToast(`Đã xóa ${deleting.length === 1 ? deleting[0].name : `${deleting.length} khách hàng`}.`);
    if (deleting.length === customers.length && query.paging.page_index > 1) {
      query.setPageIndex(query.paging.page_index - 1);
    }
    result.reload();
  }

  return (
    <div className="flex h-full min-h-0 flex-col gap-4">
      <h1 className="text-xl font-semibold">Khách hàng</h1>
      <StockPanel
        label="Danh sách khách hàng"
        searchLabel="Tìm tên, mã, số điện thoại"
        errorTitle="Không tải được khách hàng"
        emptyIcon={Users}
        query={query}
        result={result}
        columns={COLUMNS}
        action={
          <Button onClick={() => setEditing("new")}>
            <Plus className="size-4" strokeWidth={1.75} aria-hidden />
            Thêm khách hàng
          </Button>
        }
        filters={
          selected.length > 0 && (
            <div className="flex shrink-0 justify-end border-b border-zinc-200 p-3">
              <Button variant="danger" disabled={result.isLoading} onClick={() => setDeleting(selected)}>
                <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
                Xóa ({selected.length})
              </Button>
            </div>
          )
        }
        selectAll={
          <Checkbox
            label="Chọn tất cả khách hàng trên trang"
            checked={isAllSelected}
            disabled={result.isLoading || !result.data}
            onChange={() => setSelection({ scope, ids: isAllSelected ? [] : customers.map((item) => item.id) })}
          />
        }
        emptyTitle="Chưa có khách hàng nào"
        emptyDescription="Thêm khách hàng để chọn khi bán hàng."
        renderRow={(customer) => {
          const isSelected = selectedIds.includes(customer.id);
          return (
            <tr key={customer.id} className={cn("hover:bg-yellow-50", isSelected && "bg-yellow-50")}>
              <td className={cn(CELL_CLASS, "w-10")}>
                <Checkbox
                  label={`Chọn ${customer.name}`}
                  checked={isSelected}
                  disabled={result.isLoading}
                  onChange={() =>
                    setSelection({
                      scope,
                      ids: isSelected ? selectedIds.filter((id) => id !== customer.id) : [...selectedIds, customer.id],
                    })
                  }
                />
              </td>
              <td className={cn(CELL_CLASS, "font-mono text-xs tabular-nums")}>{customer.code}</td>
              <td className={cn(CELL_CLASS, "min-w-40 break-words font-medium")}>
                <Link
                  href={`/shops/${shop.id}/customers/${customer.id}`}
                  className="rounded hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
                >
                  {customer.name}
                </Link>
              </td>
              <td className={cn(CELL_CLASS, "whitespace-nowrap tabular-nums")}>{customer.phone}</td>
              <td className={cn(CELL_CLASS, "whitespace-nowrap tabular-nums text-zinc-600")}>
                {formatDateTime(customer.created_at)}
              </td>
              <td className={cn(CELL_CLASS, "whitespace-nowrap text-right")}>
                <Link
                  href={`/shops/${shop.id}/customers/${customer.id}`}
                  title="Xem chi tiết"
                  aria-label={`Xem chi tiết ${customer.name}`}
                  className="inline-flex size-9 items-center justify-center rounded-lg align-middle text-zinc-600 hover:bg-zinc-100 hover:text-zinc-900 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
                >
                  <Eye className="size-4" strokeWidth={1.75} aria-hidden />
                </Link>
                <Button
                  variant="ghost"
                  size="icon"
                  title="Sửa"
                  aria-label={`Sửa ${customer.name}`}
                  onClick={() => setEditing(customer)}
                >
                  <Pencil className="size-4" strokeWidth={1.75} aria-hidden />
                </Button>
                <Button
                  variant="ghost"
                  size="icon"
                  title="Xóa"
                  aria-label={`Xóa ${customer.name}`}
                  className="hover:bg-rose-50 hover:text-rose-700"
                  onClick={() => setDeleting([customer])}
                >
                  <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
                </Button>
              </td>
            </tr>
          );
        }}
      />
      {editing && (
        <CustomerDialog
          shopId={shop.id}
          customer={editing === "new" ? undefined : editing}
          onSaved={(customer) => {
            showToast(`Đã ${editing === "new" ? "thêm" : "cập nhật"} khách hàng ${customer.name}.`);
            setEditing(null);
            result.reload();
          }}
          onClose={() => setEditing(null)}
        />
      )}
      {deleting && (
        <ConfirmDialog
          title={`Xóa ${deleting.length === 1 ? deleting[0].name : `${deleting.length} khách hàng`}`}
          description="Phiếu tiền và công nợ sẽ bị xóa. Các đơn cũ vẫn được giữ nhưng không còn khách hàng. Không thể hoàn tác."
          confirmLabel="Xóa"
          isDangerous
          onConfirm={handleDelete}
          onClose={() => setDeleting(null)}
        />
      )}
    </div>
  );
}
