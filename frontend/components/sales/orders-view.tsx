"use client";

/**
 * DANH SÁCH ĐƠN HÀNG: tìm theo mã đơn, tên hoặc SĐT khách, sản phẩm đã mua, ngày bán, và lọc riêng đơn còn nợ.
 *
 * Bản cũ có chọn nhiều đơn để xác nhận, hủy, xóa hàng loạt. Giờ bán là lưu luôn nên không còn đơn chờ, còn xóa đơn thì
 * bỏ hẳn: đơn sai thì chủ hủy từng đơn, vẫn còn dấu vết trong danh sách.
 */
import { useState } from "react";
import { Eye, HandCoins, Printer, ReceiptText } from "lucide-react";
import { OrderSheet } from "@/components/sales/order-sheet";
import { OrderPaymentBadge } from "@/components/sales/order-status-badge";
import { useShop } from "@/components/shops/shop-context";
import { CELL_CLASS, StockPanel, type StockColumn } from "@/components/stock/stock-panel";
import { useStockQuery } from "@/components/stock/use-stock-query";
import { Button } from "@/components/ui/button";
import { CONTROL_CLASS } from "@/components/ui/field";
import { ORDER_STATUSES, printUrl, searchSaleOrders } from "@/lib/sales";
import { useQuery } from "@/lib/use-query";
import { cn, formatDateTime, formatNumber } from "@/lib/utils";
import type { SaleOrder } from "@/types/sale";

/** Màn hình điện thoại chỉ đủ chỗ cho mã đơn, khách, tổng tiền và trạng thái. Các cột ẩn được gộp vào dòng nhỏ bên dưới. */
const COLUMNS: StockColumn[] = [
  { label: "Mã đơn" },
  { label: "Thời gian", className: "hidden sm:table-cell" },
  { label: "Khách" },
  { label: "Sản phẩm", className: "hidden md:table-cell" },
  { label: "Tổng tiền", className: "text-right" },
  { label: "Còn nợ", className: "hidden text-right sm:table-cell" },
  { label: "Trạng thái" },
  { label: "Người bán", className: "hidden lg:table-cell" },
  { label: "Thao tác", className: "text-right" },
];

const EMPTY_FILTERS = { status: "", isUnpaidOnly: false, fromDate: "", toDate: "" };

/** isUnpaidOnly = true khi bấm "Xem các đơn còn nợ" từ trang Thống kê. */
export function OrdersView({ isUnpaidOnly = false }: { isUnpaidOnly?: boolean }) {
  const { shop } = useShop();
  const query = useStockQuery();
  const productQuery = useStockQuery();
  const [filters, setFilters] = useState({ ...EMPTY_FILTERS, isUnpaidOnly });
  const [opened, setOpened] = useState<SaleOrder | null>(null);

  const productKeyword = productQuery.paging.keyword;
  const body = {
    ...query.paging,
    product_keyword: productKeyword,
    unpaid_only: filters.isUnpaidOnly,
    from_date: filters.fromDate || undefined,
    to_date: filters.toDate || undefined,
    filters: filters.status ? [{ name: "status" as const, type: "EQUAL" as const, value: filters.status }] : [],
  };
  const result = useQuery(`sale-orders:${shop.id}:${JSON.stringify(body)}`, (signal) =>
    searchSaleOrders(shop.id, body, signal),
  );

  function changeFilters(changes: Partial<typeof EMPTY_FILTERS>) {
    setFilters((current) => ({ ...current, ...changes }));
    query.setPageIndex(1);
  }

  return (
    <div className="flex h-full min-h-0 flex-col gap-4">
      <h1 className="text-xl font-semibold">Đơn hàng</h1>
      <StockPanel
        label="Danh sách đơn hàng"
        searchLabel="Tìm mã đơn, tên khách, SĐT"
        errorTitle="Không tải được đơn hàng"
        emptyIcon={ReceiptText}
        query={query}
        result={result}
        columns={COLUMNS}
        isFiltered={Boolean(
          productKeyword || filters.status || filters.isUnpaidOnly || filters.fromDate || filters.toDate,
        )}
        onClearFilters={() => {
          productQuery.setText("");
          changeFilters(EMPTY_FILTERS);
        }}
        filters={
          <div className="flex shrink-0 flex-wrap items-center gap-2 border-b border-zinc-200 p-3 text-sm">
            <label
              className={cn(
                "flex h-10 cursor-pointer items-center gap-2 rounded-lg border px-3 has-focus-visible:ring-2 has-focus-visible:ring-yellow-500",
                filters.isUnpaidOnly
                  ? "border-yellow-500 bg-yellow-100/70 font-medium text-yellow-800"
                  : "border-zinc-200 text-zinc-600 hover:bg-zinc-50",
              )}
            >
              <input
                type="checkbox"
                checked={filters.isUnpaidOnly}
                onChange={(event) => changeFilters({ isUnpaidOnly: event.target.checked })}
                className="size-4 accent-yellow-500"
              />
              Khách còn nợ
            </label>
            <input
              type="search"
              aria-label="Tìm đơn có bán sản phẩm này"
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
          </div>
        }
        emptyTitle="Chưa có đơn hàng nào"
        emptyDescription="Đơn lưu ở trang Bán hàng sẽ hiện ở đây."
        renderRow={(order) => {
          const isCancelled = order.status === "CANCELLED";
          const debt = isCancelled ? 0 : order.total_amount - order.paid_amount;
          return (
            <tr key={order.id} className={cn("hover:bg-yellow-50", isCancelled && "text-zinc-500")}>
              <td className={cn(CELL_CLASS, "whitespace-nowrap")}>
                <button
                  type="button"
                  onClick={() => setOpened(order)}
                  className="rounded font-mono text-xs font-medium tabular-nums hover:text-amber-700 hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
                >
                  {order.code}
                </button>
                <div className="text-xs tabular-nums text-zinc-600 sm:hidden">{formatDateTime(order.created_at)}</div>
              </td>
              <td className={cn(CELL_CLASS, "hidden whitespace-nowrap tabular-nums sm:table-cell")}>
                {formatDateTime(order.created_at)}
              </td>
              <td className={cn(CELL_CLASS, "min-w-24 sm:min-w-32")}>
                {order.customer_name ? <div className="break-words font-medium">{order.customer_name}</div> : "—"}
                {order.customer_phone && (
                  <div className="text-xs tabular-nums text-zinc-600">{order.customer_phone}</div>
                )}
              </td>
              <td className={cn(CELL_CLASS, "hidden min-w-52 md:table-cell")}>
                {order.products.slice(0, 2).map((product) => (
                  <div key={product.id} className="break-words">
                    {product.product_name}{" "}
                    <span className="tabular-nums text-zinc-600">
                      × {formatNumber(product.product_quantity)} {product.product_unit_name}
                    </span>
                  </div>
                ))}
                {order.products.length > 2 && (
                  <div className="text-xs text-zinc-600">và {order.products.length - 2} món khác</div>
                )}
                {order.note && <div className="break-words text-xs text-zinc-600">{order.note}</div>}
              </td>
              <td className={cn(CELL_CLASS, "whitespace-nowrap text-right font-medium tabular-nums")}>
                <span className={cn(isCancelled && "line-through")}>{formatNumber(order.total_amount)}</span>
                {debt > 0 && <div className="text-xs text-rose-700 sm:hidden">nợ {formatNumber(debt)}</div>}
              </td>
              <td
                className={cn(
                  CELL_CLASS,
                  "hidden whitespace-nowrap text-right tabular-nums sm:table-cell",
                  debt > 0 && "font-medium text-rose-700",
                )}
              >
                {debt > 0 ? formatNumber(debt) : "—"}
              </td>
              <td className={CELL_CLASS}>
                <OrderPaymentBadge order={order} />
              </td>
              <td className={cn(CELL_CLASS, "hidden whitespace-nowrap text-zinc-600 lg:table-cell")}>
                {order.account_name}
              </td>
              <td className={cn(CELL_CLASS, "whitespace-nowrap text-right")}>
                <Button
                  variant="ghost"
                  size="icon"
                  title={debt > 0 ? "Xem và thu nợ" : "Xem đơn"}
                  aria-label={`${debt > 0 ? "Xem và thu nợ" : "Xem"} đơn ${order.code}`}
                  onClick={() => setOpened(order)}
                >
                  {debt > 0 ? (
                    <HandCoins className="size-4 text-amber-700" strokeWidth={1.75} aria-hidden />
                  ) : (
                    <Eye className="size-4" strokeWidth={1.75} aria-hidden />
                  )}
                </Button>
                <a
                  href={printUrl(shop.id, order.id)}
                  target="_blank"
                  rel="noopener"
                  title="In hóa đơn"
                  aria-label={`In hóa đơn ${order.code}`}
                  className="inline-flex size-9 items-center justify-center rounded-lg align-middle text-zinc-600 hover:bg-zinc-100 hover:text-zinc-900 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
                >
                  <Printer className="size-4" strokeWidth={1.75} aria-hidden />
                </a>
              </td>
            </tr>
          );
        }}
      />
      {opened && (
        <OrderSheet key={opened.id} order={opened} onChanged={result.reload} onClose={() => setOpened(null)} />
      )}
    </div>
  );
}
