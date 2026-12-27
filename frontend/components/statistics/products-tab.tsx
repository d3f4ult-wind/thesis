"use client";

import { useState } from "react";
import { Package, PackageCheck } from "lucide-react";
import { useShop } from "@/components/shops/shop-context";
import { RatioBar } from "@/components/statistics/column-chart";
import { StatisticSection } from "@/components/statistics/statistic-section";
import { StatisticTable } from "@/components/statistics/statistic-table";
import { CELL_CLASS, StockPanel, type StockColumn } from "@/components/stock/stock-panel";
import { StockStatus } from "@/components/stock/stock-status";
import { useStockQuery } from "@/components/stock/use-stock-query";
import { Badge } from "@/components/ui/badge";
import { CONTROL_CLASS } from "@/components/ui/field";
import { StateMessage } from "@/components/ui/state-message";
import {
  getCategoryStatistics,
  searchProductStatistics,
  searchStockAlerts,
  type DateRange,
} from "@/lib/statistics";
import { useQuery } from "@/lib/use-query";
import { cn, formatNumber } from "@/lib/utils";
import type { StatisticCategory, StatisticMetrics, StatisticProductField } from "@/types/statistic";

const NUMBER_CLASS = cn(CELL_CLASS, "text-right tabular-nums");

const PRODUCT_COLUMNS: StockColumn[] = [
  { label: "Sản phẩm" },
  { label: "Đơn vị" },
  { label: "SL bán", className: "text-right" },
  { label: "Số đơn", className: "text-right" },
  { label: "Doanh thu", className: "text-right" },
  { label: "Giá vốn", className: "text-right" },
  { label: "Lợi nhuận", className: "text-right" },
];

const ALERT_COLUMNS: StockColumn[] = [
  { label: "Sản phẩm" },
  { label: "Đơn vị" },
  { label: "Tồn kho", className: "text-right" },
  { label: "Tối thiểu", className: "text-right" },
  { label: "Tối đa", className: "text-right" },
  { label: "Trạng thái" },
];

const SORTS: { name: StatisticProductField; direction: "ASC" | "DESC"; label: string }[] = [
  { name: "revenue", direction: "DESC", label: "Doanh thu cao nhất" },
  { name: "quantity", direction: "DESC", label: "Bán nhiều nhất" },
  { name: "quantity", direction: "ASC", label: "Bán ít nhất" },
  { name: "profit", direction: "DESC", label: "Lợi nhuận cao nhất" },
  { name: "profit", direction: "ASC", label: "Lợi nhuận thấp nhất" },
  { name: "order_count", direction: "DESC", label: "Nhiều đơn nhất" },
];

function useRangeQuery(range: DateRange) {
  const query = useStockQuery();
  const [queriedRange, setQueriedRange] = useState(range);
  if (queriedRange !== range) {
    setQueriedRange(range);
    query.setPageIndex(1);
  }
  return query;
}

function ProductCell({ name, code, isDeleted = false }: { name: string; code: string; isDeleted?: boolean }) {
  return (
    <td className={cn(CELL_CLASS, "min-w-52")}>
      <span className="break-words font-medium">{name}</span> {isDeleted && <Badge tone="neutral">Đã xóa</Badge>}
      <div className="font-mono text-xs tabular-nums text-zinc-600">{code}</div>
    </td>
  );
}

const EMPTY_METRICS: StatisticMetrics = { order_count: 0, quantity: 0, revenue: 0, cost: 0, profit: 0 };

function isUncategorized(item: StatisticCategory) {
  return item.category_id === null && !item.deleted;
}

function toCategoryRows(items: StatisticCategory[]) {
  const total = {
    key: "all",
    name: "Tất cả",
    quantity: items.reduce((sum, item) => sum + item.quantity, 0),
    revenue: items.reduce((sum, item) => sum + item.revenue, 0),
    profit: items.reduce((sum, item) => sum + item.profit, 0),
  };
  const uncategorized = items.find(isUncategorized) ?? EMPTY_METRICS;
  return [
    total,
    ...items
      .filter((item) => !isUncategorized(item))
      .map((item) => ({ ...item, key: item.category_id ?? "deleted", name: item.category_name ?? "Sản phẩm đã xóa" })),
    { ...uncategorized, key: "uncategorized", name: "Không có danh mục" },
  ];
}

export function ProductsTab({ range }: { range: DateRange }) {
  const { shop } = useShop();
  const [sortIndex, setSortIndex] = useState(0);
  const productQuery = useRangeQuery(range);
  const alertQuery = useStockQuery();

  const dates = { from_date: range.from, to_date: range.to };
  const { name, direction } = SORTS[sortIndex];
  const productBody = { ...productQuery.paging, ...dates, sort: { name, direction } };

  const products = useQuery(`statistic-products:${shop.id}:${JSON.stringify(productBody)}`, (signal) =>
    searchProductStatistics(shop.id, productBody, signal),
  );
  const categories = useQuery(`statistic-categories:${shop.id}:${range.from}:${range.to}`, (signal) =>
    getCategoryStatistics(shop.id, range, signal),
  );
  const alerts = useQuery(`statistic-alerts:${shop.id}:${JSON.stringify(alertQuery.paging)}`, (signal) =>
    searchStockAlerts(shop.id, alertQuery.paging, signal),
  );

  return (
    <>
      <h2 className="font-semibold">Sản phẩm đã bán</h2>
      <StockPanel
        label="Sản phẩm đã bán"
        errorTitle="Không tải được thống kê"
        emptyIcon={Package}
        query={productQuery}
        result={products}
        columns={PRODUCT_COLUMNS}
        emptyTitle="Chưa bán được sản phẩm nào"
        emptyDescription="Thử chọn khoảng thời gian khác."
        action={
          <select
            aria-label="Sắp xếp sản phẩm"
            value={sortIndex}
            onChange={(event) => {
              setSortIndex(Number(event.target.value));
              productQuery.setPageIndex(1);
            }}
            className={CONTROL_CLASS}
          >
            {SORTS.map(({ label }, index) => (
              <option key={label} value={index}>
                {label}
              </option>
            ))}
          </select>
        }
        renderRow={(item) => (
          <tr key={item.product_id ?? item.product_code} className="hover:bg-yellow-50">
            <ProductCell name={item.product_name} code={item.product_code} isDeleted={item.product_id === null} />
            <td className={cn(CELL_CLASS, "text-zinc-600")}>{item.unit_name ?? "—"}</td>
            <td className={NUMBER_CLASS}>{formatNumber(item.quantity)}</td>
            <td className={NUMBER_CLASS}>{formatNumber(item.order_count)}</td>
            <td className={cn(NUMBER_CLASS, "font-medium")}>{formatNumber(item.revenue)}</td>
            <td className={NUMBER_CLASS}>{formatNumber(item.cost)}</td>
            <td className={cn(NUMBER_CLASS, "font-medium", item.profit < 0 && "text-rose-700")}>
              {formatNumber(item.profit)}
            </td>
          </tr>
        )}
      />

      <StatisticSection title="Theo danh mục" result={categories}>
        {(items) => {
          const rows = toCategoryRows(items);
          return items.length === 0 ? (
            <StateMessage
              icon={Package}
              title="Chưa bán được sản phẩm nào"
              description="Thử chọn khoảng thời gian khác."
            />
          ) : (
            <StatisticTable
              columns={["Danh mục", "SL bán", "Doanh thu", "Lợi nhuận", "Tỷ trọng doanh thu"]}
              rows={rows.map((item) => ({
                key: item.key,
                cells: [
                  item.key === "all" ? <strong key="name">{item.name}</strong> : item.name,
                  formatNumber(item.quantity),
                  formatNumber(item.revenue),
                  formatNumber(item.profit),
                  <RatioBar key="ratio" value={item.revenue} total={rows[0].revenue} />,
                ],
              }))}
            />
          );
        }}
      </StatisticSection>

      <div>
        <h2 className="font-semibold">Cảnh báo tồn kho</h2>
        <p className="text-sm text-zinc-600">Theo tồn kho hiện tại, không phụ thuộc khoảng thời gian.</p>
      </div>
      <StockPanel
        label="Cảnh báo tồn kho"
        errorTitle="Không tải được thống kê"
        emptyIcon={PackageCheck}
        query={alertQuery}
        result={alerts}
        columns={ALERT_COLUMNS}
        emptyTitle="Không có cảnh báo"
        emptyDescription="Tồn kho của mọi sản phẩm đang trong giới hạn."
        renderRow={(item) => (
          <tr key={item.product_id} className="hover:bg-yellow-50">
            <ProductCell name={item.product_name} code={item.product_code} />
            <td className={cn(CELL_CLASS, "text-zinc-600")}>{item.unit_name ?? "—"}</td>
            <td className={cn(NUMBER_CLASS, "font-medium", item.stock <= 0 && "text-rose-700")}>
              {formatNumber(item.stock)}
            </td>
            <td className={NUMBER_CLASS}>{item.min_stock === null ? "—" : formatNumber(item.min_stock)}</td>
            <td className={NUMBER_CLASS}>{item.max_stock === null ? "—" : formatNumber(item.max_stock)}</td>
            <td className={CELL_CLASS}>
              <StockStatus item={item} />
            </td>
          </tr>
        )}
      />
    </>
  );
}
