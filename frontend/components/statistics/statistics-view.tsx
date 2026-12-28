"use client";

/**
 * TRANG THỐNG KÊ, chỉ chủ vào được. Chọn khoảng ngày một lần, ba thẻ bên dưới dùng chung.
 *
 * Hai nút tải file khác nhau: "Xuất Excel" là file nhiều trang để chủ tự xem, "Sổ doanh thu" là file đúng mẫu S1a-HKD
 * để ghi sổ thuế.
 */
import { useEffect, useState } from "react";
import { BookText, Download } from "lucide-react";
import { useShop } from "@/components/shops/shop-context";
import { OtherTab } from "@/components/statistics/other-tab";
import { ProductsTab } from "@/components/statistics/products-tab";
import { RevenueTab } from "@/components/statistics/revenue-tab";
import { Button } from "@/components/ui/button";
import { CONTROL_CLASS } from "@/components/ui/field";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { downloadRevenueBook, downloadStatistic } from "@/lib/excel";
import { RANGE_PRESETS, rangeError, toRange, type DateRange, type RangePreset } from "@/lib/statistics";
import { cn } from "@/lib/utils";

const APPLY_DELAY = 600;

const TABS = [
  { value: "revenue", label: "Doanh thu" },
  { value: "products", label: "Sản phẩm" },
  { value: "other", label: "Khác" },
] as const;

export function StatisticsView() {
  const { shop } = useShop();
  const showToast = useToast();
  const [exporting, setExporting] = useState<"statistic" | "book" | null>(null);
  const [tab, setTab] = useState<(typeof TABS)[number]["value"]>("revenue");
  const [preset, setPreset] = useState<RangePreset | "custom">("30-days");
  const [range, setRange] = useState(() => toRange("30-days"));
  const [draft, setDraft] = useState(range);
  const error = rangeError(draft);

  useEffect(() => {
    if (rangeError(draft)) return;
    const timer = window.setTimeout(() => {
      setRange((current) => (current.from === draft.from && current.to === draft.to ? current : draft));
    }, APPLY_DELAY);
    return () => window.clearTimeout(timer);
  }, [draft]);

  async function handleExport(type: "statistic" | "book") {
    setExporting(type);
    try {
      await (type === "book" ? downloadRevenueBook(shop.id, draft) : downloadStatistic(shop.id, draft));
      if (type === "book" && !(shop.address && shop.tax_code)) {
        showToast("Đã tải sổ. Sổ còn thiếu địa chỉ hoặc mã số thuế, điền ở trang Cài đặt rồi tải lại.");
      }
    } catch (cause) {
      showToast(errorMessage(cause), "error");
    } finally {
      setExporting(null);
    }
  }

  function handlePreset(value: string) {
    const next = RANGE_PRESETS.find((item) => item.value === value)?.value;
    setPreset(next ?? "custom");
    if (!next) return;
    const nextRange = toRange(next);
    setRange(nextRange);
    setDraft(nextRange);
  }

  function handleDate(changes: Partial<DateRange>) {
    setPreset("custom");
    setDraft({ ...draft, ...changes });
  }

  return (
    <div className="flex flex-col gap-4">
      <div className="space-y-2">
        <h1 className="text-xl font-semibold">Thống kê</h1>
        <div role="group" aria-label="Loại thống kê" className="flex gap-1 overflow-x-auto border-b border-zinc-200">
          {TABS.map(({ value, label }) => (
            <button
              key={value}
              type="button"
              aria-pressed={tab === value}
              onClick={() => setTab(value)}
              className={cn(
                "whitespace-nowrap border-b-2 px-3 py-2 text-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-yellow-500",
                tab === value
                  ? "border-yellow-500 font-medium text-yellow-800"
                  : "border-transparent text-zinc-600 hover:text-zinc-900",
              )}
            >
              {label}
            </button>
          ))}
        </div>
      </div>

      <div className="space-y-1.5">
        <div className="flex flex-wrap items-center gap-2 text-sm">
          <select
            aria-label="Khoảng thời gian"
            value={preset}
            onChange={(event) => handlePreset(event.target.value)}
            className={CONTROL_CLASS}
          >
            {RANGE_PRESETS.map(({ value, label }) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
            <option value="custom">Tùy chọn</option>
          </select>
          <input
            type="date"
            aria-label="Từ ngày"
            aria-invalid={Boolean(error)}
            value={draft.from}
            onChange={(event) => handleDate({ from: event.target.value })}
            className={CONTROL_CLASS}
          />
          <span className="text-zinc-600">đến</span>
          <input
            type="date"
            aria-label="Đến ngày"
            aria-invalid={Boolean(error)}
            value={draft.to}
            onChange={(event) => handleDate({ to: event.target.value })}
            className={CONTROL_CLASS}
          />
          <div className="ml-auto flex flex-wrap gap-2">
            <Button
              variant="outline"
              title="Sổ doanh thu bán hàng hóa, dịch vụ theo mẫu S1a-HKD, mỗi ngày một dòng"
              loading={exporting === "book"}
              disabled={Boolean(error) || exporting !== null}
              onClick={() => handleExport("book")}
            >
              <BookText className="size-4" strokeWidth={1.75} aria-hidden />
              Sổ doanh thu S1a-HKD
            </Button>
            <Button
              variant="outline"
              loading={exporting === "statistic"}
              disabled={Boolean(error) || exporting !== null}
              onClick={() => handleExport("statistic")}
            >
              <Download className="size-4" strokeWidth={1.75} aria-hidden />
              Xuất Excel
            </Button>
          </div>
        </div>
        {error && (
          <p role="alert" className="text-sm text-rose-700">
            {error}
          </p>
        )}
      </div>

      {tab === "revenue" && <RevenueTab range={range} />}
      {tab === "products" && <ProductsTab range={range} />}
      {tab === "other" && <OtherTab range={range} />}
    </div>
  );
}
