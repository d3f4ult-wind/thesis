"use client";

import { useState } from "react";
import { Ban, Check, Eye, Pencil, ReceiptText, Trash2 } from "lucide-react";
import { OrderSheet } from "@/components/sales/order-sheet";
import { OrderStatusBadge } from "@/components/sales/order-status-badge";
import { useShop } from "@/components/shops/shop-context";
import { CELL_CLASS, StockPanel, type StockColumn } from "@/components/stock/stock-panel";
import { useStockQuery } from "@/components/stock/use-stock-query";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { CONTROL_CLASS } from "@/components/ui/field";
import { useToast } from "@/components/ui/toast";
import { orderAmount, ORDER_STATUSES, runSaleOrderAction, searchSaleOrders, type SaleOrderBulkAction } from "@/lib/sales";
import { useQuery } from "@/lib/use-query";
import { cn, formatDateTime, formatNumber } from "@/lib/utils";
import type { SaleOrder } from "@/types/sale";

const COLUMNS: StockColumn[] = [
  { label: "Mã đơn" },
  { label: "Thời gian" },
  { label: "Khách hàng" },
  { label: "Giảm giá đơn", className: "text-right" },
  { label: "Giá đơn", className: "text-right" },
  { label: "Khách trả", className: "text-right" },
  { label: "Nợ", className: "text-right" },
  { label: "Trạng thái" },
  { label: "Người tạo" },
  { label: "Ghi chú" },
  { label: "Thao tác", className: "text-right" },
];

const ACTIONS = {
  confirm: {
    label: "Xác nhận",
    done: "Đã xác nhận",
    icon: Check,
    effect: "Đơn sẽ chuyển sang đã thanh toán, xuất kho và ghi nợ cho khách.",
  },
  cancel: {
    label: "Hủy đơn",
    done: "Đã hủy",
    icon: Ban,
    effect: "Phiếu xuất kho và phiếu tiền của đơn sẽ bị xóa. Đơn đã hủy không thể xác nhận lại.",
  },
  delete: {
    label: "Xóa",
    done: "Đã xóa",
    icon: Trash2,
    effect: "Đơn, phiếu xuất kho và phiếu tiền của đơn sẽ bị xóa vĩnh viễn.",
  },
} as const;

const ACTION_NAMES: SaleOrderBulkAction[] = ["confirm", "cancel", "delete"];
const EMPTY_FILTERS = { status: "", fromDate: "", toDate: "" };

function canRun(action: SaleOrderBulkAction, order: SaleOrder) {
  if (action === "confirm") return order.status === "PENDING";
  return action === "delete" || order.status !== "CANCELLED";
}

interface OrdersViewProps {
  customerId?: string;
  onChanged?: () => void;
}

export function OrdersView({ customerId, onChanged }: OrdersViewProps) {
  const { shop } = useShop();
  const showToast = useToast();
  const query = useStockQuery();
  const productQuery = useStockQuery();
  const [filters, setFilters] = useState(EMPTY_FILTERS);
  const [selection, setSelection] = useState<{ scope: string; ids: string[] }>({ scope: "", ids: [] });
  const [opened, setOpened] = useState<SaleOrder | null>(null);
  const [pending, setPending] = useState<{ action: SaleOrderBulkAction; orders: SaleOrder[] } | null>(null);

  const productKeyword = productQuery.paging.keyword;
  const body = {
    ...query.paging,
    product_keyword: productKeyword,
    from_date: filters.fromDate || undefined,
    to_date: filters.toDate || undefined,
    filters: [
      ...(filters.status ? [{ name: "status" as const, type: "EQUAL" as const, value: filters.status }] : []),
      ...(customerId ? [{ name: "customer_id" as const, type: "EQUAL" as const, value: customerId }] : []),
    ],
  };
  const scope = `sale-orders:${shop.id}:${JSON.stringify(body)}`;
  const result = useQuery(scope, (signal) => searchSaleOrders(shop.id, body, signal));

  const orders = result.data?.items ?? [];
  const selected = orders.filter((order) => selection.scope === scope && selection.ids.includes(order.id));
  const selectedIds = selected.map((order) => order.id);
  const isAllSelected = orders.length > 0 && selected.length === orders.length;

  function changeFilters(changes: Partial<typeof EMPTY_FILTERS>) {
    setFilters((current) => ({ ...current, ...changes }));
    query.setPageIndex(1);
  }

  async function handleAction() {
    if (!pending) return;
    const { action, orders: targets } = pending;
    await runSaleOrderAction(
      shop.id,
      action,
      targets.map((order) => order.id),
    );
    setPending(null);
    setSelection({ scope: "", ids: [] });
    showToast(`${ACTIONS[action].done} ${targets.length === 1 ? `đơn ${targets[0].code}` : `${targets.length} đơn`}.`);
    const isLeavingPage = action === "delete" || filters.status !== "";
    if (isLeavingPage && targets.length === orders.length && query.paging.page_index > 1) {
      query.setPageIndex(query.paging.page_index - 1);
    }
    result.reload();
    onChanged?.();
  }

  return (
    <div className={cn("flex min-h-0 flex-col gap-4", customerId ? "flex-1" : "h-full")}>
      {!customerId && <h1 className="text-xl font-semibold">Đơn hàng</h1>}
      <StockPanel
        label="Danh sách đơn hàng"
        searchLabel="Tìm mã đơn, khách hàng, ghi chú, người tạo"
        errorTitle="Không tải được đơn hàng"
        emptyIcon={ReceiptText}
        query={query}
        result={result}
        columns={customerId ? COLUMNS.filter(({ label }) => label !== "Khách hàng") : COLUMNS}
        isFiltered={Boolean(productKeyword || filters.status || filters.fromDate || filters.toDate)}
        onClearFilters={() => {
          productQuery.setText("");
          changeFilters(EMPTY_FILTERS);
        }}
        filters={
          <div className="flex shrink-0 flex-wrap items-center gap-2 border-b border-zinc-200 p-3 text-sm">
            <input
              type="search"
              aria-label="Tìm đơn theo tên hoặc mã sản phẩm"
              placeholder="Có sản phẩm..."
              value={productQuery.text}
              onChange={(event) => {
                productQuery.setText(event.target.value);
                query.setPageIndex(1);
              }}
              className={cn(CONTROL_CLASS, "w-44")}
            />
            <select
              aria-label="Trạng thái"
              value={filters.status}
              onChange={(event) => changeFilters({ status: event.target.value })}
              className={CONTROL_CLASS}
            >
              <option value="">Tất cả trạng thái</option>
              {ORDER_STATUSES.map(({ value, label }) => (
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
            {selected.length > 0 && (
              <div className="ml-auto flex flex-wrap gap-2">
                {ACTION_NAMES.map((action) => {
                  const { label, icon: Icon } = ACTIONS[action];
                  const isAllowed = selected.every((order) => canRun(action, order));
                  return (
                    <Button
                      key={action}
                      variant={action === "confirm" ? "primary" : action === "cancel" ? "outline" : "danger"}
                      disabled={result.isLoading || !isAllowed}
                      title={isAllowed ? undefined : "Có đơn đã chọn không ở trạng thái phù hợp"}
                      onClick={() => setPending({ action, orders: selected })}
                    >
                      <Icon className="size-4" strokeWidth={1.75} aria-hidden />
                      {label} ({selected.length})
                    </Button>
                  );
                })}
              </div>
            )}
          </div>
        }
        selectAll={
          <Checkbox
            label="Chọn tất cả đơn trên trang"
            checked={isAllSelected}
            disabled={result.isLoading || !result.data}
            onChange={() => setSelection({ scope, ids: isAllSelected ? [] : orders.map((order) => order.id) })}
          />
        }
        emptyTitle="Chưa có đơn hàng nào"
        emptyDescription="Đơn tạo ở màn bán hàng sẽ xuất hiện tại đây."
        renderRow={(order) => {
          const isSelected = selectedIds.includes(order.id);
          const OpenIcon = order.status === "CANCELLED" ? Eye : Pencil;
          const openLabel = order.status === "CANCELLED" ? "Xem đơn" : "Sửa đơn";
          return (
            <tr key={order.id} className={cn("hover:bg-yellow-50", isSelected && "bg-yellow-50")}>
              <td className={cn(CELL_CLASS, "w-10")}>
                <Checkbox
                  label={`Chọn đơn ${order.code}`}
                  checked={isSelected}
                  disabled={result.isLoading}
                  onChange={() =>
                    setSelection({
                      scope,
                      ids: isSelected ? selectedIds.filter((id) => id !== order.id) : [...selectedIds, order.id],
                    })
                  }
                />
              </td>
              <td className={cn(CELL_CLASS, "whitespace-nowrap font-mono text-xs tabular-nums")}>{order.code}</td>
              <td className={cn(CELL_CLASS, "whitespace-nowrap tabular-nums")}>{formatDateTime(order.created_at)}</td>
              {!customerId && (
                <td className={cn(CELL_CLASS, "min-w-32")}>
                  {order.customer_id && (
                    <>
                      <div className="break-words">{order.customer_name}</div>
                      <div className="font-mono text-xs tabular-nums text-zinc-600">{order.customer_code}</div>
                    </>
                  )}
                </td>
              )}
              <td className={cn(CELL_CLASS, "text-right tabular-nums")}>{formatNumber(order.discount)}</td>
              <td className={cn(CELL_CLASS, "text-right tabular-nums")}>{formatNumber(orderAmount(order))}</td>
              <td className={cn(CELL_CLASS, "text-right font-medium tabular-nums")}>
                {formatNumber(order.paid_amount)}
              </td>
              <td className={cn(CELL_CLASS, "text-right tabular-nums")}>
                {order.customer_id ? formatNumber(order.debt_amount) : "—"}
              </td>
              <td className={CELL_CLASS}>
                <OrderStatusBadge status={order.status} />
              </td>
              <td className={cn(CELL_CLASS, "min-w-32")}>
                <div className="break-words">{order.account_name}</div>
                <div className="text-xs tabular-nums text-zinc-600">{order.account_phone}</div>
              </td>
              <td className={cn(CELL_CLASS, "min-w-40 break-words text-zinc-600")}>{order.note}</td>
              <td className={cn(CELL_CLASS, "whitespace-nowrap text-right")}>
                <Button
                  variant="ghost"
                  size="icon"
                  title={openLabel}
                  aria-label={`${openLabel} ${order.code}`}
                  onClick={() => setOpened(order)}
                >
                  <OpenIcon className="size-4" strokeWidth={1.75} aria-hidden />
                </Button>
                {ACTION_NAMES.filter((action) => canRun(action, order)).map((action) => {
                  const { label, icon: Icon } = ACTIONS[action];
                  return (
                    <Button
                      key={action}
                      variant="ghost"
                      size="icon"
                      title={label}
                      aria-label={`${label} ${order.code}`}
                      className={cn(action !== "confirm" && "hover:bg-rose-50 hover:text-rose-700")}
                      onClick={() => setPending({ action, orders: [order] })}
                    >
                      <Icon className="size-4" strokeWidth={1.75} aria-hidden />
                    </Button>
                  );
                })}
              </td>
            </tr>
          );
        }}
      />
      {opened && (
        <OrderSheet
          shopId={shop.id}
          order={opened}
          onSaved={() => {
            showToast(`Đã cập nhật đơn ${opened.code}.`);
            setOpened(null);
            result.reload();
            onChanged?.();
          }}
          onClose={() => setOpened(null)}
        />
      )}
      {pending && (
        <ConfirmDialog
          title={`${ACTIONS[pending.action].label} ${pending.orders.length === 1 ? pending.orders[0].code : `${pending.orders.length} đơn`}`}
          description={ACTIONS[pending.action].effect}
          confirmLabel={ACTIONS[pending.action].label}
          isDangerous={pending.action !== "confirm"}
          onConfirm={handleAction}
          onClose={() => setPending(null)}
        />
      )}
    </div>
  );
}
