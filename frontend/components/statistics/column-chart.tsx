"use client";

/** Biểu đồ cột tự vẽ bằng CSS, không cần thư viện. Rê chuột hoặc chạm vào một cột thì hiện số chi tiết. */
import { useState } from "react";
import { formatCompact, formatRatio } from "@/lib/statistics";
import { cn, formatNumber } from "@/lib/utils";

export interface ChartPoint {
  key: string;
  label: string;
  axisLabel: string;
  values: number[];
  extra?: { label: string; value: string }[];
}

interface ColumnChartProps {
  label: string;
  series: { label: string; className: string }[];
  points: ChartPoint[];
}

const TICK_COUNT = 4;
const MAX_AXIS_LABELS = 12;

function toTicks(values: number[]): number[] {
  const min = Math.min(0, ...values);
  const max = Math.max(0, ...values);
  const rawStep = (max - min || 1) / TICK_COUNT;
  const magnitude = 10 ** Math.floor(Math.log10(rawStep));
  const step = Math.max(1, ([1, 2, 5, 10].find((item) => item * magnitude >= rawStep) ?? 10) * magnitude);
  const first = Math.floor(min / step);
  const last = Math.max(first + 1, Math.ceil(max / step));
  return Array.from({ length: last - first + 1 }, (_, index) => (first + index) * step);
}

export function ColumnChart({ label, series, points }: ColumnChartProps) {
  const [activeIndex, setActiveIndex] = useState<number | null>(null);
  const ticks = toTicks(points.flatMap((point) => point.values));
  const bottom = ticks[0];
  const height = ticks[ticks.length - 1] - bottom;
  const toPercent = (value: number) => ((value - bottom) / height) * 100;
  const zero = toPercent(0);
  const labelStep = Math.ceil(points.length / MAX_AXIS_LABELS);
  const active = activeIndex === null ? undefined : points[activeIndex];
  const activeCenter = activeIndex === null ? 0 : ((activeIndex + 0.5) / points.length) * 100;

  return (
    <div className="p-4">
      {series.length > 1 && (
        <ul className="mb-3 flex flex-wrap gap-4 text-sm text-zinc-600">
          {series.map((item) => (
            <li key={item.label} className="flex items-center gap-2">
              <span aria-hidden className={cn("size-3 rounded-sm", item.className)} />
              {item.label}
            </li>
          ))}
        </ul>
      )}
      <div className="overflow-x-auto pt-2">
        <div
          role="img"
          aria-label={`${label}. Số liệu chi tiết: ${points
            .filter((point) => point.values.some((value) => value !== 0))
            .map((point) => `${point.label}: ${point.values.map(formatNumber).join(", ")}`)
            .join("; ")}`}
          className="flex min-w-160 gap-2 text-xs tabular-nums text-zinc-600"
        >
          <div className="relative h-56 w-14 shrink-0">
            {ticks.map((tick) => (
              <span key={tick} className="absolute right-0 translate-y-1/2" style={{ bottom: `${toPercent(tick)}%` }}>
                {Math.abs(tick) < 10_000 ? formatNumber(tick) : formatCompact(tick)}
              </span>
            ))}
          </div>
          <div className="min-w-0 flex-1">
            <div className="relative h-56" onMouseLeave={() => setActiveIndex(null)}>
              {ticks.map((tick) => (
                <div
                  key={tick}
                  className={cn("absolute inset-x-0 h-px", tick === 0 ? "bg-zinc-300" : "bg-zinc-100")}
                  style={{ bottom: `${toPercent(tick)}%` }}
                />
              ))}
              <div className="absolute inset-0 flex">
                {points.map((point, index) => (
                  <div
                    key={point.key}
                    onMouseEnter={() => setActiveIndex(index)}
                    onClick={() => setActiveIndex(index)}
                    className={cn(
                      "flex h-full min-w-0 flex-1 justify-center gap-0.5 px-px",
                      activeIndex === index && "bg-zinc-900/5",
                    )}
                  >
                    {point.values.map((value, valueIndex) => (
                      <div key={series[valueIndex].label} className="relative h-full min-w-0 max-w-6 flex-1">
                        <div
                          className={cn(
                            "absolute inset-x-0",
                            value < 0 ? "rounded-b" : "rounded-t",
                            series[valueIndex].className,
                          )}
                          style={{
                            bottom: `${Math.min(zero, toPercent(value))}%`,
                            height: `${Math.abs(toPercent(value) - zero)}%`,
                          }}
                        />
                      </div>
                    ))}
                  </div>
                ))}
              </div>
              {active && (
                <div
                  className="pointer-events-none absolute top-0 z-10 whitespace-nowrap rounded-lg border border-zinc-200 bg-white px-3 py-2 shadow-md"
                  style={{ left: `${activeCenter}%`, transform: `translateX(-${activeCenter}%)` }}
                >
                  <p className="font-medium text-zinc-900">{active.label}</p>
                  {active.values.map((value, index) => (
                    <p key={series[index].label} className="mt-1 flex items-center gap-2">
                      <span aria-hidden className={cn("size-2 rounded-sm", series[index].className)} />
                      {series[index].label}
                      <span className="ml-auto pl-3 font-medium text-zinc-900">{formatNumber(value)}</span>
                    </p>
                  ))}
                  {active.extra?.map((item) => (
                    <p key={item.label} className="mt-1 flex gap-2">
                      {item.label}
                      <span className="ml-auto pl-3 font-medium text-zinc-900">{item.value}</span>
                    </p>
                  ))}
                </div>
              )}
            </div>
            <div className="mt-2 flex h-4">
              {points.map((point, index) => (
                <span key={point.key} className="flex min-w-0 flex-1 justify-center whitespace-nowrap">
                  {index % labelStep === 0 && point.axisLabel}
                </span>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

/** Thanh ngang nhỏ trong bảng: phần này chiếm bao nhiêu phần trăm của tổng. */
export function RatioBar({ value, total }: { value: number; total: number }) {
  const percent = total > 0 ? Math.min(100, Math.max(0, (value / total) * 100)) : 0;
  return (
    <div className="flex items-center justify-end gap-2">
      <div aria-hidden className="h-2 w-24 overflow-hidden rounded-r bg-zinc-100">
        <div className="h-full rounded-r bg-amber-600" style={{ width: `${percent}%` }} />
      </div>
      <span className="w-14">{formatRatio(value, total)}</span>
    </div>
  );
}
