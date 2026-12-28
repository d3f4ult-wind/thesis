"use client";

/**
 * SỔ KHO CỦA CẢ CỬA HÀNG: mọi lần tồn thay đổi, loại gì, do ai, còn lại bao nhiêu.
 * Chỉ xem. Cả giao diện, máy chủ và database đều không có chỗ sửa hay xóa dòng nào.
 */
import { useState } from "react";
import { NotebookText } from "lucide-react";
import { useShop } from "@/components/shops/shop-context";
import { CELL_CLASS, StockPanel, type StockColumn } from "@/components/stock/stock-panel";
import { StockTypeBadge } from "@/components/stock/stock-type-badge";
import { useStockQuery } from "@/components/stock/use-stock-query";
import { CONTROL_CLASS } from "@/components/ui/field";
import { searchStockHistory, STOCK_TYPES } from "@/lib/stock";
import { useQuery } from "@/lib/use-query";
import { cn, formatDateTime, formatNumber } from "@/lib/utils";

const COLUMNS: StockColumn[] = [
  { label: "Thời gian" },
  { label: "Sản phẩm" },
  { label: "Loại" },
  { label: "Thay đổi", className: "text-right" },
  { label: "Còn lại", className: "text-right" },
  { label: "Ghi chú" },
  { label: "Người làm" },
];

const EMPTY_FILTERS = { type: "", fromDate: "", toDate: "" };

export function StockLedgerView() {
  const { shop } = useShop();
  const query = useStockQuery();
  const [filters, setFilters] = useState(EMPTY_FILTERS);
  const body = {
    ...query.paging,
    from_date: filters.fromDate || undefined,
    to_date: filters.toDate || undefined,
    filters: filters.type ? [{ name: "type" as const, type: "EQUAL" as const, value: filters.type }] : [],
  };
  const result = useQuery(`stock-ledger:${shop.id}:${JSON.stringify(body)}`, (signal) =>
    searchStockHistory(shop.id, body, signal),
  );

  function changeFilters(changes: Partial<typeof EMPTY_FILTERS>) {
    setFilters((current) => ({ ...current, ...changes }));
    query.setPageIndex(1);
  }

  return (
    <StockPanel
      label="Sổ kho"
      searchLabel="Tìm sản phẩm, mã đơn, mã phiếu"
      errorTitle="Không tải được sổ kho"
      emptyIcon={NotebookText}
      query={query}
      result={result}
      columns={COLUMNS}
      isFiltered={Boolean(filters.type || filters.fromDate || filters.toDate)}
      onClearFilters={() => changeFilters(EMPTY_FILTERS)}
      filters={
        <div className="flex shrink-0 flex-wrap items-center gap-2 border-b border-zinc-200 p-3 text-sm">
          <select
            aria-label="Loại thay đổi"
            value={filters.type}
            onChange={(event) => changeFilters({ type: event.target.value })}
            className={CONTROL_CLASS}
          >
            <option value="">Mọi loại</option>
            {STOCK_TYPES.map(({ value, label }) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </select>
          <input
            type="date"
            aria-label="Từ ngày"
            max={filters.toDate || undefined}
            value={filters.fromDate}
            onChange={(event) => changeFilters({ fromDate: event.target.value })}
            className={CONTROL_CLASS}
          />
          <span className="text-zinc-600">đến</span>
          <input
            type="date"
            aria-label="Đến ngày"
            min={filters.fromDate || undefined}
            value={filters.toDate}
            onChange={(event) => changeFilters({ toDate: event.target.value })}
            className={CONTROL_CLASS}
          />
        </div>
      }
      emptyTitle="Sổ kho chưa có dòng nào"
      emptyDescription="Bán hàng, nhập hàng hay kiểm kê thì sổ tự ghi một dòng."
      renderRow={(entry) => (
        <tr key={entry.id} className="hover:bg-yellow-50">
          <td className={cn(CELL_CLASS, "whitespace-nowrap tabular-nums")}>{formatDateTime(entry.created_at)}</td>
          <td className={cn(CELL_CLASS, "min-w-52")}>
            <div className="break-words font-medium">{entry.product_name}</div>
            <div className="font-mono text-xs tabular-nums text-zinc-600">{entry.product_code}</div>
          </td>
          <td className={CELL_CLASS}>
            <StockTypeBadge type={entry.type} />
          </td>
          <td
            className={cn(
              CELL_CLASS,
              "whitespace-nowrap text-right font-medium tabular-nums",
              entry.amount > 0 ? "text-emerald-700" : "text-rose-700",
            )}
          >
            {entry.amount > 0 && "+"}
            {formatNumber(entry.amount)} {entry.unit_name}
          </td>
          <td className={cn(CELL_CLASS, "whitespace-nowrap text-right tabular-nums", entry.balance < 0 && "text-rose-700")}>
            {formatNumber(entry.balance)}
          </td>
          <td className={cn(CELL_CLASS, "min-w-40 break-words text-zinc-600")}>{entry.note ?? "—"}</td>
          <td className={cn(CELL_CLASS, "whitespace-nowrap text-zinc-600")}>{entry.account_name}</td>
        </tr>
      )}
    />
  );
}
