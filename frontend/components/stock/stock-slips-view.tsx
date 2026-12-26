"use client";

import { useState } from "react";
import { Plus, Trash2 } from "lucide-react";
import { useShop } from "@/components/shops/shop-context";
import { CreateSlipSheet } from "@/components/stock/create-slip-sheet";
import { CELL_CLASS, StockPanel, type StockColumn } from "@/components/stock/stock-panel";
import { useStockQuery } from "@/components/stock/use-stock-query";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { useToast } from "@/components/ui/toast";
import { deleteStockSlip, searchStockSlips, type StockKind } from "@/lib/stock";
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
  const [deleting, setDeleting] = useState<StockSlip | null>(null);
  const name = kind === "import" ? "phiếu nhập" : "phiếu xuất";
  const result = useQuery(`stock-${kind}:${shop.id}:${JSON.stringify(query.paging)}`, (signal) =>
    searchStockSlips(
      shop.id,
      { filters: [{ name: "amount", type: kind === "import" ? "GT" : "LT", value: "0" }], ...query.paging },
      signal,
    ),
  );

  async function handleDelete(slip: StockSlip) {
    await deleteStockSlip(shop.id, slip.id);
    setDeleting(null);
    showToast(`Đã xóa ${name}.`);
    if (result.data?.items.length === 1 && query.paging.page_index > 1) {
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
        emptyTitle={`Chưa có ${name} nào`}
        emptyDescription={`Tạo ${name} đầu tiên cho cửa hàng.`}
        action={
          <Button onClick={() => setIsCreating(true)}>
            <Plus className="size-4" strokeWidth={1.75} aria-hidden />
            Tạo {name}
          </Button>
        }
        renderRow={(slip) => (
          <tr key={slip.id} className="hover:bg-yellow-50">
            <td className={cn(CELL_CLASS, "whitespace-nowrap tabular-nums")}>{formatDateTime(slip.created_at)}</td>
            <td className={cn(CELL_CLASS, "min-w-52")}>
              <div className="break-words font-medium">{slip.product_name}</div>
              <div className="font-mono text-xs tabular-nums text-zinc-600">{slip.product_code}</div>
            </td>
            <td className={cn(CELL_CLASS, "text-right font-medium tabular-nums")}>
              {formatNumber(Math.abs(slip.amount))}
            </td>
            <td className={cn(CELL_CLASS, "min-w-40 break-words text-zinc-600")}>{slip.note ?? "—"}</td>
            <td className={cn(CELL_CLASS, "whitespace-nowrap tabular-nums text-zinc-600")}>{slip.account_phone}</td>
            <td className={cn(CELL_CLASS, "text-right")}>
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
