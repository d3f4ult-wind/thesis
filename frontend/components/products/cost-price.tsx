"use client";

/** Ô giá nhập trong bảng (đang che thì hiện chấm, bấm vào mới thấy) và nút "Hiện hết" ở đầu cột. */
import { Eye, EyeOff } from "lucide-react";
import type { CostReveal } from "@/components/products/use-cost-reveal";
import { formatMoney } from "@/lib/utils";
import type { Product } from "@/types/warehouse";

const BUTTON_CLASS =
  "inline-flex items-center gap-1 rounded px-1 hover:text-amber-700 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500";

/** Luôn đúng 6 chấm, để nhìn số chấm không đoán được giá có mấy chữ số. */
export const COST_MASK = "••••••";

export function CostPrice({ product, reveal }: { product: Pick<Product, "id" | "name" | "cost_price">; reveal: CostReveal }) {
  if (product.cost_price === null) return <>—</>;
  if (reveal.isAllRevealed) return <>{formatMoney(product.cost_price)}</>;
  const isRevealed = reveal.isRevealed(product.id);
  return (
    <button
      type="button"
      aria-pressed={isRevealed}
      aria-label={isRevealed ? `Che giá nhập của ${product.name}` : `Xem giá nhập của ${product.name}`}
      title={isRevealed ? "Bấm để che lại" : "Bấm để xem riêng món này"}
      onClick={() => reveal.toggle(product.id)}
      className={BUTTON_CLASS}
    >
      {isRevealed ? formatMoney(product.cost_price) : COST_MASK}
    </button>
  );
}

export function RevealAllButton({ reveal }: { reveal: CostReveal }) {
  const Icon = reveal.isAllRevealed ? EyeOff : Eye;
  return (
    <button
      type="button"
      aria-pressed={reveal.isAllRevealed}
      title={reveal.isAllRevealed ? "Che giá nhập của mọi món" : "Hiện giá nhập của mọi món trong 30 giây"}
      onClick={reveal.toggleAll}
      className={`${BUTTON_CLASS} whitespace-nowrap text-xs font-medium text-amber-700`}
    >
      <Icon className="size-3.5" strokeWidth={1.75} aria-hidden />
      {reveal.isAllRevealed ? "Che hết" : "Hiện hết"}
    </button>
  );
}
