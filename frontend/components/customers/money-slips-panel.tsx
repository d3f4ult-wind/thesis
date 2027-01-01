"use client";

import { useState } from "react";
import { Banknote, Pencil, Trash2 } from "lucide-react";
import { MoneySlipDialog } from "@/components/customers/money-slip-dialog";
import { useShop } from "@/components/shops/shop-context";
import { CELL_CLASS, StockPanel, type StockColumn } from "@/components/stock/stock-panel";
import { useStockQuery } from "@/components/stock/use-stock-query";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { useToast } from "@/components/ui/toast";
import { deleteMoneySlips, searchMoneySlips } from "@/lib/money";
import { useQuery } from "@/lib/use-query";
import { cn, formatDateTime, formatNumber } from "@/lib/utils";
import type { MoneySlip } from "@/types/money";

const COLUMNS: StockColumn[] = [
  { label: "Thời gian" },
  { label: "Nguồn" },
  { label: "Số tiền", className: "text-right" },
  { label: "Người tạo" },
  { label: "Thao tác", className: "text-right" },
];

interface MoneySlipsPanelProps {
  customerId: string;
  version: number;
  onChanged: () => void;
}

export function MoneySlipsPanel({ customerId, version, onChanged }: MoneySlipsPanelProps) {
  const { shop } = useShop();
  const showToast = useToast();
  const query = useStockQuery();
  const [selection, setSelection] = useState<{ scope: string; ids: string[] }>({ scope: "", ids: [] });
  const [editing, setEditing] = useState<MoneySlip | null>(null);
  const [deletingIds, setDeletingIds] = useState<string[] | null>(null);
  const scope = `money:${version}:${shop.id}:${customerId}:${JSON.stringify(query.paging)}`;
  const result = useQuery(scope, (signal) =>
    searchMoneySlips(
      shop.id,
      { ...query.paging, filters: [{ name: "customer_id", type: "EQUAL", value: customerId }] },
      signal,
    ),
  );

  const slipIds = result.data?.items.filter((slip) => !slip.sale_order_id).map((slip) => slip.id) ?? [];
  const selectedIds = slipIds.filter((id) => selection.scope === scope && selection.ids.includes(id));
  const isAllSelected = slipIds.length > 0 && selectedIds.length === slipIds.length;

  async function handleDelete() {
    if (!deletingIds) return;
    await deleteMoneySlips(shop.id, deletingIds);
    setDeletingIds(null);
    setSelection({ scope: "", ids: [] });
    showToast(`Đã xóa ${deletingIds.length} phiếu tiền.`);
    if (result.data?.items.length === deletingIds.length && query.paging.page_index > 1) {
      query.setPageIndex(query.paging.page_index - 1);
    }
    result.reload();
    onChanged();
  }

  return (
    <>
      <StockPanel
        label="Danh sách phiếu tiền"
        searchLabel="Tìm mã đơn, người tạo"
        errorTitle="Không tải được phiếu tiền"
        emptyIcon={Banknote}
        query={query}
        result={result}
        columns={COLUMNS}
        selectAll={
          <Checkbox
            label="Chọn tất cả phiếu tiền trên trang"
            checked={isAllSelected}
            disabled={result.isLoading || slipIds.length === 0}
            onChange={() => setSelection({ scope, ids: isAllSelected ? [] : slipIds })}
          />
        }
        action={
          selectedIds.length > 0 && (
            <Button variant="danger" disabled={result.isLoading} onClick={() => setDeletingIds(selectedIds)}>
              <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
              Xóa đã chọn ({selectedIds.length})
            </Button>
          )
        }
        emptyTitle="Chưa có phiếu tiền nào"
        emptyDescription="Phiếu được tạo khi đơn đã thanh toán còn nợ hoặc khi điều chỉnh công nợ."
        renderRow={(slip) => {
          const isSelected = selectedIds.includes(slip.id);
          const time = formatDateTime(slip.created_at);
          return (
            <tr key={slip.id} className={cn("hover:bg-yellow-50", isSelected && "bg-yellow-50")}>
              <td className={cn(CELL_CLASS, "w-10")}>
                <Checkbox
                  label={`Chọn phiếu tiền ${time}`}
                  checked={isSelected}
                  disabled={result.isLoading || slip.sale_order_id !== null}
                  onChange={() =>
                    setSelection({
                      scope,
                      ids: isSelected ? selectedIds.filter((id) => id !== slip.id) : [...selectedIds, slip.id],
                    })
                  }
                />
              </td>
              <td className={cn(CELL_CLASS, "whitespace-nowrap tabular-nums")}>{time}</td>
              <td className={cn(CELL_CLASS, "whitespace-nowrap")}>
                {slip.sale_order_id ? (
                  <span className="font-mono text-sm tabular-nums">{slip.sale_order_code}</span>
                ) : (
                  "Điều chỉnh công nợ"
                )}
              </td>
              <td className={cn(CELL_CLASS, "text-right font-medium tabular-nums")}>{formatNumber(slip.amount)}</td>
              <td className={cn(CELL_CLASS, "min-w-32")}>
                <div className="break-words">{slip.account_name}</div>
                <div className="text-xs tabular-nums text-zinc-600">{slip.account_phone}</div>
              </td>
              <td className={cn(CELL_CLASS, "whitespace-nowrap text-right")}>
                {slip.sale_order_id ? (
                  <span className="text-xs text-zinc-600">Theo đơn hàng</span>
                ) : (
                  <>
                    <Button
                      variant="ghost"
                      size="icon"
                      title="Sửa phiếu"
                      aria-label={`Sửa phiếu tiền ${time}`}
                      onClick={() => setEditing(slip)}
                    >
                      <Pencil className="size-4" strokeWidth={1.75} aria-hidden />
                    </Button>
                    <Button
                      variant="ghost"
                      size="icon"
                      title="Xóa phiếu"
                      aria-label={`Xóa phiếu tiền ${time}`}
                      className="hover:bg-rose-50 hover:text-rose-700"
                      onClick={() => setDeletingIds([slip.id])}
                    >
                      <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
                    </Button>
                  </>
                )}
              </td>
            </tr>
          );
        }}
      />
      {editing && (
        <MoneySlipDialog
          shopId={shop.id}
          slip={editing}
          onSaved={() => {
            showToast("Đã cập nhật phiếu tiền.");
            setEditing(null);
            result.reload();
            onChanged();
          }}
          onClose={() => setEditing(null)}
        />
      )}
      {deletingIds && (
        <ConfirmDialog
          title="Xóa phiếu tiền"
          description={`Xóa vĩnh viễn ${deletingIds.length} phiếu tiền? Công nợ của khách sẽ được tính lại.`}
          confirmLabel="Xóa phiếu"
          isDangerous
          onConfirm={handleDelete}
          onClose={() => setDeletingIds(null)}
        />
      )}
    </>
  );
}
