"use client";

/**
 * DOANH THU VÀ LÃI GỘP. Ba điều cần nhớ khi đọc số ở đây:
 *   - Doanh thu tính theo ngày BÁN, kể cả đơn khách còn nợ. Đơn đã hủy không tính.
 *   - Lãi gộp = doanh thu trừ giá nhập của chính những món đã bán, chưa trừ tiền thuê nhà, điện, lương.
 *   - Giá nhập lấy theo lúc bán. Hôm nay nhập hàng đắt hơn thì lãi của đơn hôm qua không đổi.
 */
import { useState } from "react";
import Link from "next/link";
import { ReceiptText } from "lucide-react";
import { useShop } from "@/components/shops/shop-context";
import { ColumnChart } from "@/components/statistics/column-chart";
import { StatisticSection } from "@/components/statistics/statistic-section";
import { StatisticTable } from "@/components/statistics/statistic-table";
import { CONTROL_CLASS } from "@/components/ui/field";
import { StateMessage } from "@/components/ui/state-message";
import {
  countDays,
  formatDate,
  formatPeriod,
  formatRatio,
  getRevenueStatistic,
  type DateRange,
} from "@/lib/statistics";
import { useQuery } from "@/lib/use-query";
import { cn, formatMoney, formatNumber } from "@/lib/utils";
import type { StatisticDetail, StatisticPeriod, StatisticRevenue, StatisticSummary } from "@/types/statistic";

const PERIOD_LABELS: Record<StatisticPeriod, string> = { DAY: "ngày", WEEK: "tuần", MONTH: "tháng", YEAR: "năm" };

/** maxDays: khoảng dài hơn mức này thì không cho chọn, vì biểu đồ sẽ có quá nhiều cột, không đọc được. */
const PERIODS: { value: StatisticPeriod; label: string; maxDays: number }[] = [
  { value: "DAY", label: "Theo ngày", maxDays: 366 },
  { value: "WEEK", label: "Theo tuần", maxDays: 366 * 3 },
  { value: "MONTH", label: "Theo tháng", maxDays: Infinity },
  { value: "YEAR", label: "Theo năm", maxDays: Infinity },
];
const SERIES = [
  { label: "Doanh thu", className: "bg-amber-600" },
  { label: "Lãi gộp", className: "bg-sky-700" },
];

interface Metric {
  label: string;
  isNeutral?: boolean;
  isRatio?: boolean;
  value: (summary: StatisticSummary) => number;
}

const METRICS: Metric[] = [
  { label: "Doanh thu", value: (item) => item.revenue },
  { label: "Lãi gộp", value: (item) => item.profit },
  { label: "Số đơn", value: (item) => item.order_count },
  {
    label: "Lãi gộp trên doanh thu",
    isRatio: true,
    value: (item) => (item.revenue === 0 ? 0 : item.profit / item.revenue),
  },
  {
    label: "Trung bình một đơn",
    value: (item) => (item.order_count === 0 ? 0 : Math.round(item.revenue / item.order_count)),
  },
  { label: "Tổng giảm giá", isNeutral: true, value: (item) => item.discount },
];

function MetricCard({ metric, data }: { metric: Metric; data: StatisticRevenue }) {
  const value = metric.value(data.summary);
  const previous = metric.value(data.previous_summary);
  const change = value - previous;
  const format = (amount: number) => (metric.isRatio ? formatRatio(amount, 1) : formatNumber(amount));
  const changeText = metric.isRatio
    ? `${formatNumber(Math.round(Math.abs(change) * 1000) / 10)} điểm %`
    : formatRatio(Math.abs(change), Math.abs(previous));

  return (
    <div className="min-w-0 rounded-xl border border-zinc-200 bg-white p-4 shadow-xs">
      <p className="text-sm text-zinc-600">{metric.label}</p>
      <p className="mt-1 break-words text-xl font-semibold tabular-nums">{format(value)}</p>
      <p
        className={cn(
          "mt-1 text-xs tabular-nums",
          metric.isNeutral || change === 0 ? "text-zinc-600" : change > 0 ? "text-emerald-700" : "text-rose-700",
        )}
      >
        {change === 0 ? "Không đổi" : `${change > 0 ? "▲ Tăng" : "▼ Giảm"}${changeText === "—" ? "" : ` ${changeText}`}`}
      </p>
      <p className="text-xs tabular-nums text-zinc-600">Kỳ trước: {format(previous)}</p>
    </div>
  );
}

function detailLabel(detail: StatisticDetail, period: StatisticPeriod) {
  return formatPeriod(detail.from_date, period);
}

function toCells(item: StatisticSummary) {
  return [
    formatNumber(item.order_count),
    formatNumber(item.quantity),
    formatNumber(item.discount),
    formatNumber(item.revenue),
    formatNumber(item.cost),
    formatNumber(item.profit),
  ];
}

export function RevenueTab({ range }: { range: DateRange }) {
  const { shop } = useShop();
  const [chosenPeriod, setChosenPeriod] = useState<StatisticPeriod | "">("");
  const days = countDays(range);
  // Đang xem theo ngày mà đổi sang khoảng 3 năm thì quay về để máy tự chọn
  const selectedPeriod = PERIODS.some((item) => item.value === chosenPeriod && days <= item.maxDays) ? chosenPeriod : "";
  const result = useQuery(`statistic-revenue:${shop.id}:${range.from}:${range.to}:${selectedPeriod}`, (signal) =>
    getRevenueStatistic(shop.id, range, selectedPeriod, signal),
  );
  const { data } = result;
  const periodLabel = data ? PERIOD_LABELS[data.period] : "";

  return (
    <>
      {data && !result.error && (
        <div className={cn("space-y-2", result.isLoading && "opacity-50")}>
          <div className="grid grid-cols-2 gap-3 md:grid-cols-3 2xl:grid-cols-6">
            {METRICS.map((metric) => (
              <MetricCard key={metric.label} metric={metric} data={data} />
            ))}
          </div>
          <p className="text-xs tabular-nums text-zinc-600">
            Kỳ trước: {formatDate(data.previous_from_date)} – {formatDate(data.previous_to_date)}. Lãi gộp chưa trừ tiền
            thuê nhà, điện nước, lương.
          </p>
          {data.debt_amount > 0 && (
            <p className="rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-sm tabular-nums text-amber-800">
              Trong doanh thu kỳ này, khách đã trả {formatMoney(data.paid_amount)}, còn nợ{" "}
              <strong>{formatMoney(data.debt_amount)}</strong>.{" "}
              <Link href={`/shops/${shop.id}/orders?unpaid=1`} className="font-medium underline">
                Xem các đơn còn nợ
              </Link>
            </p>
          )}
        </div>
      )}
      <StatisticSection
        title={`Doanh thu và lãi gộp${data ? ` theo ${periodLabel}` : ""}`}
        action={
          <select
            aria-label="Gộp số liệu theo"
            value={selectedPeriod}
            onChange={(event) => setChosenPeriod(event.target.value as StatisticPeriod | "")}
            className={cn(CONTROL_CLASS, "h-9")}
          >
            <option value="">Máy tự chọn</option>
            {PERIODS.map(({ value, label, maxDays }) => (
              <option key={value} value={value} disabled={days > maxDays}>
                {label}
              </option>
            ))}
          </select>
        }
        result={result}
      >
        {({ details, period, summary }) =>
          summary.order_count === 0 ? (
            <StateMessage
              icon={ReceiptText}
              title="Chưa bán đơn nào"
              description="Thử chọn khoảng thời gian khác."
            />
          ) : (
            <>
              <ColumnChart
                label={`Doanh thu và lãi gộp theo ${PERIOD_LABELS[period]}`}
                series={SERIES}
                points={details.map((detail) => ({
                  key: detail.from_date,
                  label: detailLabel(detail, period),
                  axisLabel:
                    period === "DAY" || period === "WEEK"
                      ? formatDate(detail.from_date).slice(0, 5)
                      : detailLabel(detail, period),
                  values: [detail.revenue, detail.profit],
                  extra: [{ label: "Số đơn", value: formatNumber(detail.order_count) }],
                }))}
              />
              <div className="border-t border-zinc-200">
                <StatisticTable
                  columns={["Thời gian", "Số đơn", "SL bán", "Giảm giá", "Doanh thu", "Giá vốn", "Lãi gộp"]}
                  rows={details.map((detail) => ({
                    key: detail.from_date,
                    cells: [
                      <span key="label" className="whitespace-nowrap tabular-nums">
                        {detailLabel(detail, period)}
                      </span>,
                      ...toCells(detail),
                    ],
                  }))}
                  footer={["Tổng", ...toCells(summary)]}
                />
              </div>
            </>
          )
        }
      </StatisticSection>
    </>
  );
}
