"use client";

import { useState } from "react";
import { FileSpreadsheet, Plus, Trash2 } from "lucide-react";
import { ImportExcelDialog } from "@/components/excel/import-excel-dialog";
import { useShop } from "@/components/shops/shop-context";
import { CreateSlipSheet } from "@/components/stock/create-slip-sheet";
import { CELL_CLASS, StockPanel, type StockColumn } from "@/components/stock/stock-panel";
import { useStockQuery } from "@/components/stock/use-stock-query";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { useToast } from "@/components/ui/toast";
import { deleteStockSlip, deleteStockSlips, searchStockSlips, type StockKind } from "@/lib/stock";
import { useQuery } from "@/lib/use-query";
import { cn, formatDateTime, formatNumber } from "@/lib/utils";
import type { StockSlip } from "@/types/warehouse";

const COLUMNS: StockColumn[] = [
  { label: "Thời gian" },
  { label: "Sản phẩm" },
  { label: "Số lượng", className: "text-right" },
  { label: "Ghi chú" },
  { label: "Người tạo" },
  { label: "Thao tác", className: "text-right" },
];

export function StockSlipsView({ kind }: { kind: StockKind }) {
  const { shop } = useShop();
  const showToast = useToast();
  const query = useStockQuery();
  const [isCreating, setIsCreating] = useState(false);
  const [isImporting, setIsImporting] = useState(false);
  const [deleting, setDeleting] = useState<StockSlip | null>(null);
  const [selection, setSelection] = useState<{ scope: string; ids: string[] }>({ scope: "", ids: [] });
  const [isDeletingSelected, setIsDeletingSelected] = useState(false);
  const name = kind === "import" ? "phiếu nhập" : "phiếu xuất";
  const scope = `stock-${kind}:${shop.id}:${JSON.stringify(query.paging)}`;
  const result = useQuery(scope, (signal) =>
    searchStockSlips(
      shop.id,
      { filters: [{ name: "amount", type: kind === "import" ? "GT" : "LT", value: "0" }], ...query.paging },
      signal,
    ),
  );

  const slipIds = result.data?.items.filter((slip) => !slip.sale_order_id).map((slip) => slip.id) ?? [];
  const selectedIds = slipIds.filter((id) => selection.scope === scope && selection.ids.includes(id));
  const isAllSelected = slipIds.length > 0 && selectedIds.length === slipIds.length;

  function handleSelect(id: string) {
    setSelection({
      scope,
      ids: selectedIds.includes(id) ? selectedIds.filter((item) => item !== id) : [...selectedIds, id],
    });
  }

  async function handleDelete(slip: StockSlip) {
    await deleteStockSlip(shop.id, slip.id);
    setDeleting(null);
    finishDelete(1, `Đã xóa ${name}.`);
  }

  async function handleDeleteSelected() {
    await deleteStockSlips(shop.id, selectedIds);
    setIsDeletingSelected(false);
    finishDelete(selectedIds.length, `Đã xóa ${selectedIds.length} ${name}.`);
  }

  function finishDelete(count: number, message: string) {
    showToast(message);
    if (result.data?.items.length === count && query.paging.page_index > 1) {
      query.setPageIndex(query.paging.page_index - 1);
    }
    result.reload();
  }

  return (
    <>
      <StockPanel
        label={`Danh sách ${name}`}
        query={query}
        result={result}
        columns={COLUMNS}
        selectAll={
          <Checkbox
            label={`Chọn tất cả ${name} trên trang`}
            checked={isAllSelected}
            disabled={result.isLoading || slipIds.length === 0}
            onChange={() => setSelection({ scope, ids: isAllSelected ? [] : slipIds })}
          />
        }
        emptyTitle={`Chưa có ${name} nào`}
        emptyDescription={`Tạo ${name} đầu tiên cho cửa hàng.`}
        action={
          <div className="flex shrink-0 flex-wrap justify-end gap-2">
            {selectedIds.length > 0 && (
              <Button variant="danger" disabled={result.isLoading} onClick={() => setIsDeletingSelected(true)}>
                <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
                Xóa đã chọn ({selectedIds.length})
              </Button>
            )}
            <Button variant="outline" onClick={() => setIsImporting(true)}>
              <FileSpreadsheet className="size-4" strokeWidth={1.75} aria-hidden />
              Nhập Excel
            </Button>
            <Button onClick={() => setIsCreating(true)}>
              <Plus className="size-4" strokeWidth={1.75} aria-hidden />
              Tạo {name}
            </Button>
          </div>
        }
        renderRow={(slip) => (
          <tr key={slip.id} className={cn("hover:bg-yellow-50", selectedIds.includes(slip.id) && "bg-yellow-50")}>
            <td className={cn(CELL_CLASS, "w-10")}>
              <Checkbox
                label={`Chọn ${name} của ${slip.product_name}`}
                checked={selectedIds.includes(slip.id)}
                disabled={result.isLoading || slip.sale_order_id !== null}
                onChange={() => handleSelect(slip.id)}
              />
            </td>
            <td className={cn(CELL_CLASS, "whitespace-nowrap tabular-nums")}>{formatDateTime(slip.created_at)}</td>
            <td className={cn(CELL_CLASS, "min-w-52")}>
              <div className="break-words font-medium">{slip.product_name}</div>
              <div className="font-mono text-xs tabular-nums text-zinc-600">{slip.product_code}</div>
            </td>
            <td className={cn(CELL_CLASS, "text-right font-medium tabular-nums")}>
              {formatNumber(Math.abs(slip.amount))}
            </td>
            <td className={cn(CELL_CLASS, "min-w-40 break-words text-zinc-600")}>{slip.note ?? "—"}</td>
            <td className={cn(CELL_CLASS, "min-w-32")}>
              <div className="break-words">{slip.account_name}</div>
              <div className="text-xs tabular-nums text-zinc-600">{slip.account_phone}</div>
            </td>
            <td className={cn(CELL_CLASS, "text-right")}>
              {slip.sale_order_id ? (
                <span className="whitespace-nowrap text-xs text-zinc-600">Theo đơn hàng</span>
              ) : (
                <Button
                  variant="ghost"
                  size="icon"
                  title="Xóa phiếu"
                  aria-label={`Xóa ${name} của ${slip.product_name}`}
                  className="hover:bg-rose-50 hover:text-rose-700"
                  onClick={() => setDeleting(slip)}
                >
                  <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
                </Button>
              )}
            </td>
          </tr>
        )}
      />
      {isCreating && (
        <CreateSlipSheet
          shopId={shop.id}
          kind={kind}
          onSaved={() => {
            setIsCreating(false);
            showToast(`Đã tạo ${name}.`);
            result.reload();
          }}
          onClose={() => setIsCreating(false)}
        />
      )}
      {isImporting && (
        <ImportExcelDialog
          shopId={shop.id}
          type={kind === "import" ? "STOCK_IMPORT" : "STOCK_EXPORT"}
          title={`Nhập ${name} từ Excel`}
          onImported={(count) => {
            setIsImporting(false);
            showToast(`Đã tạo ${count} ${name}.`);
            result.reload();
          }}
          onClose={() => setIsImporting(false)}
        />
      )}
      {isDeletingSelected && (
        <ConfirmDialog
          title={`Xóa ${name}`}
          description={`Xóa vĩnh viễn ${selectedIds.length} ${name} đã chọn? Tồn kho sẽ được tính lại.`}
          confirmLabel="Xóa phiếu"
          isDangerous
          onConfirm={handleDeleteSelected}
          onClose={() => setIsDeletingSelected(false)}
        />
      )}
      {deleting && (
        <ConfirmDialog
          title={`Xóa ${name}`}
          description={`Xóa vĩnh viễn ${name} ${formatNumber(Math.abs(deleting.amount))} của ${deleting.product_name}? Tồn kho sẽ được tính lại.`}
          confirmLabel="Xóa phiếu"
          isDangerous
          onConfirm={() => handleDelete(deleting)}
          onClose={() => setDeleting(null)}
        />
      )}
    </>
  );
}
