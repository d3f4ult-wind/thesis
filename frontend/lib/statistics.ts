/** Thống kê: chọn khoảng thời gian, gọi API và viết số cho gọn trên biểu đồ. Chỉ chủ cửa hàng gọi được. */
import { request } from "@/lib/api";
import type { PagedResponse, TableFilterRequest } from "@/types/paging";
import type {
  StatisticAccount,
  StatisticCategory,
  StatisticPeriod,
  StatisticProduct,
  StatisticProductField,
  StatisticRevenue,
  StatisticSlowProduct,
  StatisticStockAlert,
  StatisticTime,
} from "@/types/statistic";

export interface DateRange {
  from: string;
  to: string;
}

type SearchBody = Omit<TableFilterRequest<StatisticProductField>, "filters">;

const TODAY_FORMAT = new Intl.DateTimeFormat("en-CA", {
  timeZone: "Asia/Ho_Chi_Minh",
  year: "numeric",
  month: "2-digit",
  day: "2-digit",
});
const COMPACT_FORMAT = new Intl.NumberFormat("vi-VN", { notation: "compact", maximumFractionDigits: 1 });
const PERCENT_FORMAT = new Intl.NumberFormat("vi-VN", { style: "percent", maximumFractionDigits: 1 });

export const RANGE_PRESETS = [
  { value: "today", label: "Hôm nay" },
  { value: "7-days", label: "7 ngày qua" },
  { value: "30-days", label: "30 ngày qua" },
  { value: "this-month", label: "Tháng này" },
  { value: "last-month", label: "Tháng trước" },
  { value: "6-months", label: "6 tháng qua" },
  { value: "this-year", label: "Năm nay" },
  { value: "3-years", label: "3 năm qua" },
] as const;

export type RangePreset = (typeof RANGE_PRESETS)[number]["value"];

function addDays(date: string, days: number): string {
  const value = new Date(`${date}T00:00:00Z`);
  value.setUTCDate(value.getUTCDate() + days);
  return value.toISOString().slice(0, 10);
}

export function toRange(preset: RangePreset): DateRange {
  const to = TODAY_FORMAT.format(new Date());
  const [year, month] = to.split("-").map(Number);
  switch (preset) {
    case "today":
      return { from: to, to };
    case "7-days":
      return { from: addDays(to, -6), to };
    case "30-days":
      return { from: addDays(to, -29), to };
    case "this-month":
      return { from: `${to.slice(0, 7)}-01`, to };
    case "last-month":
      // Ngày 0 của tháng này chính là ngày cuối cùng của tháng trước
      return {
        from: new Date(Date.UTC(year, month - 2, 1)).toISOString().slice(0, 10),
        to: new Date(Date.UTC(year, month - 1, 0)).toISOString().slice(0, 10),
      };
    case "6-months":
      return { from: new Date(Date.UTC(year, month - 6, 1)).toISOString().slice(0, 10), to };
    case "this-year":
      return { from: `${year}-01-01`, to };
    case "3-years":
      return { from: `${year - 2}-01-01`, to };
  }
}

export function rangeError({ from, to }: DateRange): string {
  if (!from || !to) return "Vui lòng chọn đủ ngày bắt đầu và ngày kết thúc.";
  if (![from, to].every((date) => /^\d{4}-/.test(date))) return "Năm phải từ 1 đến 9999.";
  return from > to ? "Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu." : "";
}

/** Số ngày của khoảng thời gian, tính cả ngày đầu và ngày cuối. */
export function countDays({ from, to }: DateRange): number {
  return Math.round((Date.parse(to) - Date.parse(from)) / 86_400_000) + 1;
}

export function formatDate(date: string): string {
  return date.split("-").reverse().join("/");
}

export function formatPeriod(date: string, period: StatisticPeriod): string {
  if (period === "YEAR") return date.slice(0, 4);
  if (period === "WEEK") return `Tuần ${formatDate(date)}`;
  return period === "MONTH" ? formatDate(date.slice(0, 7)) : formatDate(date);
}

export function formatCompact(value: number): string {
  return COMPACT_FORMAT.format(value);
}

export function formatRatio(value: number, total: number): string {
  return total === 0 ? "—" : PERCENT_FORMAT.format(value / total);
}

function rangeUrl(path: string, shopId: string, range: DateRange) {
  return `/statistic/${path}?shop_id=${encodeURIComponent(shopId)}&from_date=${range.from}&to_date=${range.to}`;
}

function search<T>(path: string, shopId: string, body: SearchBody, signal?: AbortSignal) {
  return request<PagedResponse<T>>(`/statistic/${path}/search?shop_id=${encodeURIComponent(shopId)}`, {
    method: "POST",
    body: { ...body, filters: [] },
    signal,
  });
}

/** period bỏ trống thì máy chủ tự chọn: tới 2 tháng xem theo ngày, tới 2 năm xem theo tháng, dài hơn xem theo năm. */
export function getRevenueStatistic(
  shopId: string,
  range: DateRange,
  period: StatisticPeriod | "",
  signal?: AbortSignal,
) {
  const suffix = period ? `&period=${period}` : "";
  return request<StatisticRevenue>(rangeUrl("revenue", shopId, range) + suffix, { signal });
}

/** Hàng còn trong kho mà đã lâu không bán được cái nào. */
export function getSlowProducts(shopId: string, days: number, signal?: AbortSignal) {
  return request<StatisticSlowProduct[]>(
    `/statistic/slow-product?shop_id=${encodeURIComponent(shopId)}&days=${days}`,
    { signal },
  );
}

export function getCategoryStatistics(shopId: string, range: DateRange, signal?: AbortSignal) {
  return request<StatisticCategory[]>(rangeUrl("category", shopId, range), { signal });
}

export function getAccountStatistics(shopId: string, range: DateRange, signal?: AbortSignal) {
  return request<StatisticAccount[]>(rangeUrl("account", shopId, range), { signal });
}

export function getTimeStatistic(shopId: string, range: DateRange, signal?: AbortSignal) {
  return request<StatisticTime>(rangeUrl("time", shopId, range), { signal });
}

export function searchProductStatistics(shopId: string, body: SearchBody, signal?: AbortSignal) {
  return search<StatisticProduct>("product", shopId, body, signal);
}

export function searchStockAlerts(shopId: string, body: SearchBody, signal?: AbortSignal) {
  return search<StatisticStockAlert>("stock-alert", shopId, body, signal);
}
