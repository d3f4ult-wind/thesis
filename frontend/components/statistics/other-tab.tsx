"use client";

import { Users } from "lucide-react";
import { OrderStatusBadge } from "@/components/sales/order-status-badge";
import { useShop } from "@/components/shops/shop-context";
import { ColumnChart, RatioBar } from "@/components/statistics/column-chart";
import { StatisticSection } from "@/components/statistics/statistic-section";
import { StatisticTable } from "@/components/statistics/statistic-table";
import { StateMessage } from "@/components/ui/state-message";
import { getAccountStatistics, getRevenueStatistic, getTimeStatistic, type DateRange } from "@/lib/statistics";
import { useQuery } from "@/lib/use-query";
import { formatNumber } from "@/lib/utils";
import type { StatisticTimeSlot } from "@/types/statistic";

const WEEKDAYS = ["Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "Chủ nhật"];
const ORDER_SERIES = [{ label: "Số đơn", className: "bg-amber-600" }];

function toPoints(slots: StatisticTimeSlot[], toLabel: (value: number) => string, toAxisLabel = toLabel) {
  return slots.map((slot) => ({
    key: String(slot.value),
    label: toLabel(slot.value),
    axisLabel: toAxisLabel(slot.value),
    values: [slot.order_count],
    extra: [{ label: "Doanh thu", value: formatNumber(slot.revenue) }],
  }));
}

export function OtherTab({ range }: { range: DateRange }) {
  const { shop } = useShop();
  const scope = `${shop.id}:${range.from}:${range.to}`;
  const accounts = useQuery(`statistic-accounts:${scope}`, (signal) => getAccountStatistics(shop.id, range, signal));
  const revenue = useQuery(`statistic-statuses:${scope}`, (signal) => getRevenueStatistic(shop.id, range, signal));
  const times = useQuery(`statistic-times:${scope}`, (signal) => getTimeStatistic(shop.id, range, signal));

  return (
    <>
      <StatisticSection title="Theo nhân viên" result={accounts}>
        {(items) => {
          const total = items.reduce((sum, item) => sum + item.revenue, 0);
          return items.length === 0 ? (
            <StateMessage
              icon={Users}
              title="Chưa có đơn đã thanh toán"
              description="Thử chọn khoảng thời gian khác."
            />
          ) : (
            <StatisticTable
              columns={["Nhân viên", "Số đơn", "Doanh thu", "Lợi nhuận", "Tỷ trọng doanh thu"]}
              rows={items.map((item) => ({
                key: item.account_phone,
                cells: [
                  <div key="account">
                    <div className="break-words">{item.account_name}</div>
                    <div className="text-xs tabular-nums text-zinc-600">{item.account_phone}</div>
                  </div>,
                  formatNumber(item.order_count),
                  formatNumber(item.revenue),
                  formatNumber(item.profit),
                  <RatioBar key="ratio" value={item.revenue} total={total} />,
                ],
              }))}
            />
          );
        }}
      </StatisticSection>

      <StatisticSection title="Theo trạng thái đơn" result={revenue}>
        {({ statuses }) => {
          const total = statuses.reduce((sum, item) => sum + item.order_count, 0);
          return (
            <StatisticTable
              columns={["Trạng thái", "Số đơn", "Tỷ lệ"]}
              rows={statuses.map((item) => ({
                key: item.status,
                cells: [
                  <OrderStatusBadge key="status" status={item.status} />,
                  formatNumber(item.order_count),
                  <RatioBar key="ratio" value={item.order_count} total={total} />,
                ],
              }))}
              footer={["Tổng", formatNumber(total), ""]}
            />
          );
        }}
      </StatisticSection>

      <StatisticSection title="Số đơn theo khung giờ" result={times}>
        {({ hours }) => (
          <ColumnChart
            label="Số đơn theo khung giờ"
            series={ORDER_SERIES}
            points={toPoints(
              hours,
              (hour) => `${hour}:00 – ${hour}:59`,
              (hour) => `${hour}h`,
            )}
          />
        )}
      </StatisticSection>

      <StatisticSection title="Số đơn theo thứ trong tuần" result={times}>
        {({ weekdays }) => (
          <ColumnChart
            label="Số đơn theo thứ trong tuần"
            series={ORDER_SERIES}
            points={toPoints(weekdays, (weekday) => WEEKDAYS[weekday - 1])}
          />
        )}
      </StatisticSection>
    </>
  );
}
