"use client";

/**
 * GIỎ HÀNG: bảng các món đang mua, sửa được số lượng và đơn giá, giảm giá cả đơn.
 *
 * Bản cũ có ô giảm giá cho từng dòng. Quán mặc cả theo cách "vòi này lấy 480 thôi", nên giờ sửa thẳng đơn giá,
 * giá niêm yết hiện gạch ngang bên cạnh để biết đã bớt bao nhiêu.
 */
import { useId } from "react";
import { Minus, Plus, Trash2 } from "lucide-react";
import { DiscountInput } from "@/components/sales/discount-input";
import { Button } from "@/components/ui/button";
import { MoneyInput } from "@/components/ui/money-field";
import { NumberInput } from "@/components/ui/number-input";
import { TABLE_CLASS } from "@/components/ui/table";
import { addQuantity, lineTotal, moneyToWords, QUANTITY_DECIMALS, QUANTITY_DIGITS } from "@/lib/money";
import { draftAmount, goodsTotal, lineError, type OrderDraft, type OrderLine } from "@/lib/sales";
import { cn, formatMoney, formatNumber } from "@/lib/utils";

const CELL_CLASS = "border-b border-zinc-200 px-2 py-2.5";
const STEP_CLASS =
  "flex h-8 w-7 shrink-0 items-center justify-center rounded-lg border border-zinc-200 text-zinc-600 hover:bg-zinc-50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500 disabled:opacity-40";

interface OrderEditorProps {
  draft: OrderDraft;
  onChange: (draft: OrderDraft) => void;
}

export function OrderEditor({ draft, onChange }: OrderEditorProps) {
  const id = useId();
  const total = goodsTotal(draft.lines);
  const amount = draftAmount(draft);

  function updateLine(productId: string, changes: Partial<OrderLine>) {
    onChange({
      ...draft,
      lines: draft.lines.map((line) => (line.productId === productId ? { ...line, ...changes } : line)),
    });
  }

  if (draft.lines.length === 0) {
    return (
      <p className="rounded-lg border border-dashed border-zinc-300 px-4 py-10 text-center text-sm text-zinc-600">
        Chưa có món nào. Bấm vào sản phẩm trong danh sách để thêm vào đơn.
      </p>
    );
  }

  return (
    <div className="space-y-4">
      <div className="relative overflow-x-auto rounded-lg border border-zinc-200">
        <table className={TABLE_CLASS}>
          <thead>
            <tr className="bg-zinc-50 text-zinc-600">
              <th scope="col" className={cn(CELL_CLASS, "font-medium")}>Sản phẩm</th>
              <th scope="col" className={cn(CELL_CLASS, "w-px whitespace-nowrap text-center font-medium")}>Số lượng</th>
              <th scope="col" className={cn(CELL_CLASS, "w-32 text-right font-medium")}>Đơn giá</th>
              <th scope="col" className={cn(CELL_CLASS, "whitespace-nowrap text-right font-medium")}>Thành tiền</th>
              <th scope="col" className={CELL_CLASS}>
                <span className="sr-only">Thao tác</span>
              </th>
            </tr>
          </thead>
          <tbody>
            {draft.lines.map((line) => {
              const error = lineError(line);
              const isOverStock = line.stock !== null && line.quantity > line.stock;
              return (
                <tr key={line.productId} className="align-top">
                  <td className={cn(CELL_CLASS, "min-w-32")}>
                    <div className="break-words font-medium">{line.name}</div>
                    <div className={cn("text-xs tabular-nums", isOverStock ? "text-rose-700" : "text-zinc-600")}>
                      {line.stock === null ? "Không theo dõi tồn" : `Tồn ${formatNumber(line.stock)} ${line.unitName}`}
                      {isOverStock && ", vượt tồn"}
                    </div>
                    {error && <div className="text-xs text-rose-700">{error}</div>}
                  </td>
                  <td className={cn(CELL_CLASS, "whitespace-nowrap")}>
                    <div className="flex items-center gap-1">
                      <button
                        type="button"
                        aria-label={`Bớt 1 ${line.name}`}
                        disabled={line.quantity <= 1}
                        className={STEP_CLASS}
                        onClick={() => updateLine(line.productId, { quantity: addQuantity(line.quantity, -1) })}
                      >
                        <Minus className="size-3.5" strokeWidth={2} aria-hidden />
                      </button>
                      <NumberInput
                        aria-label={`Số lượng ${line.name}`}
                        aria-invalid={Boolean(error)}
                        maxDigits={QUANTITY_DIGITS}
                        decimals={QUANTITY_DECIMALS}
                        value={line.quantity}
                        onChange={(quantity) => updateLine(line.productId, { quantity })}
                        className={cn("h-8 w-14 px-1! text-center!", error && "border-rose-400")}
                      />
                      <button
                        type="button"
                        aria-label={`Thêm 1 ${line.name}`}
                        className={STEP_CLASS}
                        onClick={() => updateLine(line.productId, { quantity: addQuantity(line.quantity, 1) })}
                      >
                        <Plus className="size-3.5" strokeWidth={2} aria-hidden />
                      </button>
                    </div>
                    <p className="mt-0.5 text-center text-xs text-zinc-600">{line.unitName}</p>
                  </td>
                  <td className={cn(CELL_CLASS, "text-right tabular-nums")}>
                    <MoneyInput
                      aria-label={`Đơn giá ${line.name}`}
                      value={String(line.price)}
                      onChange={(value) => updateLine(line.productId, { price: Number(value) })}
                      className="h-8 w-28 px-2!"
                    />
                    {line.price !== line.salePrice && (
                      <p className="text-xs text-zinc-600">
                        Niêm yết <s>{formatNumber(line.salePrice)}</s>
                      </p>
                    )}
                    <p className="ml-auto max-w-28 text-xs text-zinc-500">{moneyToWords(line.price)}</p>
                  </td>
                  <td className={cn(CELL_CLASS, "whitespace-nowrap pt-4 text-right font-medium tabular-nums")}>
                    {formatNumber(lineTotal(line.price, line.quantity))}
                  </td>
                  <td className={cn(CELL_CLASS, "w-10 px-0.5")}>
                    <Button
                      variant="ghost"
                      size="icon"
                      title="Bỏ khỏi đơn"
                      aria-label={`Bỏ ${line.name} khỏi đơn`}
                      className="hover:bg-rose-50 hover:text-rose-700"
                      onClick={() =>
                        onChange({ ...draft, lines: draft.lines.filter((item) => item.productId !== line.productId) })
                      }
                    >
                      <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
                    </Button>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>

      <div className="space-y-2.5 text-sm">
        <div className="flex items-center justify-between gap-3">
          <span className="text-zinc-600">Tổng tiền hàng</span>
          <span className="font-medium tabular-nums">{formatMoney(total)}</span>
        </div>
        <div className="flex items-center justify-between gap-3">
          <label htmlFor={`${id}-discount`} className="text-zinc-600">
            Giảm giá cả đơn
          </label>
          <DiscountInput
            id={`${id}-discount`}
            label="Giảm giá cả đơn"
            isInvalid={amount < 0}
            value={draft}
            base={total}
            onChange={(discount) => onChange({ ...draft, ...discount })}
            className="w-28"
          />
        </div>
        <div className="flex items-center justify-between gap-3">
          <label htmlFor={`${id}-amount`} className="font-semibold">
            Khách phải trả
          </label>
          <NumberInput
            id={`${id}-amount`}
            title="Gõ số tiền chốt với khách, máy tự tính phần giảm giá"
            maxDigits={13}
            value={amount}
            onChange={(value) => onChange({ ...draft, discount: Math.max(0, total - value), discountPercent: null })}
            className="w-44 font-semibold"
          />
        </div>
        {amount < 0 ? (
          <p role="alert" className="text-right text-rose-700">
            Giảm giá không được lớn hơn tổng tiền hàng.
          </p>
        ) : (
          <p className="text-right text-xs text-zinc-600">{moneyToWords(amount)}</p>
        )}
      </div>
    </div>
  );
}
