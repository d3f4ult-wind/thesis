"use client";

import { useId } from "react";
import { Trash2 } from "lucide-react";
import { CustomerCombobox } from "@/components/sales/customer-combobox";
import { DiscountInput } from "@/components/sales/discount-input";
import { Button } from "@/components/ui/button";
import { TextAreaField, TextField } from "@/components/ui/field";
import { NumberInput } from "@/components/ui/number-input";
import { TABLE_CLASS } from "@/components/ui/table";
import { draftAmount, draftDebt, goodsTotal, lineError, lineTotal, type OrderDraft, type OrderLine } from "@/lib/sales";
import { cn, formatNumber } from "@/lib/utils";

export function hasIncompleteDate(container: HTMLElement | null): boolean {
  return Boolean(container?.querySelector<HTMLInputElement>('input[type="datetime-local"]')?.validity.badInput);
}

const CELL_CLASS = "border-b border-zinc-200 px-3 py-2.5";

interface OrderEditorProps {
  shopId: string;
  draft: OrderDraft;
  isReadOnly?: boolean;
  emptyMessage?: string;
  dateHint?: string;
  addProduct?: React.ReactNode;
  onChange: (draft: OrderDraft) => void;
}

export function OrderEditor({
  shopId,
  draft,
  isReadOnly = false,
  emptyMessage = "Chưa có sản phẩm. Chọn sản phẩm trong danh sách để thêm vào đơn.",
  dateHint,
  addProduct,
  onChange,
}: OrderEditorProps) {
  const id = useId();
  const total = goodsTotal(draft.lines);
  const amount = draftAmount(draft);

  function updateLine(key: string, changes: Partial<OrderLine>) {
    onChange({ ...draft, lines: draft.lines.map((line) => (line.key === key ? { ...line, ...changes } : line)) });
  }

  return (
    <div className="space-y-4">
      <CustomerCombobox
        shopId={shopId}
        value={draft.customer}
        disabled={isReadOnly}
        onChange={(customer) => onChange({ ...draft, customer, debtAmount: customer ? draft.debtAmount : null })}
      />
      {draft.lines.length === 0 ? (
        <p className="rounded-lg border border-dashed border-zinc-300 px-4 py-8 text-center text-sm text-zinc-600">
          {emptyMessage}
        </p>
      ) : (
        <div className="relative overflow-x-auto rounded-lg border border-zinc-200">
          <table className={TABLE_CLASS}>
            <thead>
              <tr className="bg-zinc-50 text-zinc-600">
                <th scope="col" className={cn(CELL_CLASS, "font-medium")}>Sản phẩm</th>
                <th scope="col" className={cn(CELL_CLASS, "w-px whitespace-nowrap text-right font-medium")}>Số lượng</th>
                <th scope="col" className={cn(CELL_CLASS, "text-right font-medium")}>Giảm giá</th>
                <th scope="col" className={cn(CELL_CLASS, "whitespace-nowrap text-right font-medium")}>Thành tiền</th>
                {!isReadOnly && (
                  <th scope="col" className={CELL_CLASS}>
                    <span className="sr-only">Thao tác</span>
                  </th>
                )}
              </tr>
            </thead>
            <tbody>
              {draft.lines.map((line) => {
                const error = lineError(line);
                return (
                  <tr key={line.key}>
                    <td className={cn(CELL_CLASS, "min-w-40")}>
                      <div className="break-words font-medium">{line.name}</div>
                      <div className="font-mono text-xs tabular-nums text-zinc-600">{line.code}</div>
                      <div className="text-xs tabular-nums text-zinc-600">Đơn giá {formatNumber(line.price)}</div>
                      {line.stock !== null && line.quantity > line.stock && (
                        <div className="text-xs tabular-nums text-amber-800">
                          Vượt tồn kho hiện tại ({formatNumber(line.stock)})
                        </div>
                      )}
                      {error && <div className="text-xs text-rose-700">{error}</div>}
                    </td>
                    <td className={cn(CELL_CLASS, "text-right tabular-nums")}>
                      {isReadOnly ? (
                        formatNumber(line.quantity)
                      ) : (
                        <NumberInput
                          aria-label={`Số lượng ${line.name}`}
                          aria-invalid={Boolean(error)}
                          maxDigits={10}
                          value={line.quantity}
                          onChange={(quantity) => updateLine(line.key, { quantity })}
                          className="w-16 px-2!"
                        />
                      )}
                    </td>
                    <td className={cn(CELL_CLASS, "text-right tabular-nums")}>
                      {isReadOnly ? (
                        formatNumber(line.discount)
                      ) : (
                        <DiscountInput
                          label={`Giảm giá ${line.name}`}
                          isInvalid={Boolean(error)}
                          value={line}
                          base={line.price * line.quantity}
                          onChange={(discount) => updateLine(line.key, discount)}
                          className="w-24"
                        />
                      )}
                    </td>
                    <td className={cn(CELL_CLASS, "text-right font-medium tabular-nums")}>
                      {formatNumber(lineTotal(line))}
                    </td>
                    {!isReadOnly && (
                      <td className={cn(CELL_CLASS, "w-12 px-1.5")}>
                        <Button
                          variant="ghost"
                          size="icon"
                          title="Bỏ khỏi đơn"
                          aria-label={`Bỏ ${line.name} khỏi đơn`}
                          className="hover:bg-rose-50 hover:text-rose-700"
                          onClick={() =>
                            onChange({ ...draft, lines: draft.lines.filter((item) => item.key !== line.key) })
                          }
                        >
                          <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
                        </Button>
                      </td>
                    )}
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
      {addProduct}
      <div className="space-y-2.5 text-sm">
        <div className="flex items-center justify-between gap-3">
          <span className="text-zinc-600">Tổng tiền hàng</span>
          <span className="font-medium tabular-nums">{formatNumber(total)}</span>
        </div>
        <div className="flex items-center justify-between gap-3">
          <label htmlFor={`${id}-discount`} className="text-zinc-600">
            Giảm giá đơn
          </label>
          <DiscountInput
            id={`${id}-discount`}
            label="Giảm giá đơn"
            isSigned
            disabled={isReadOnly}
            value={draft}
            base={total}
            onChange={(discount) => onChange({ ...draft, ...discount })}
            className="w-28"
          />
        </div>
        <div className="flex items-center justify-between gap-3">
          <span className="text-xl font-bold text-amber-600">Giá đơn</span>
          <span className="text-xl font-bold tabular-nums text-amber-600">{formatNumber(amount)}</span>
        </div>
        {amount < 0 && (
          <p role="alert" className="text-right text-rose-700">
            Giảm giá đơn không được lớn hơn tổng tiền hàng.
          </p>
        )}
        <div className="flex items-center justify-between gap-3">
          <label htmlFor={`${id}-paid`} className="font-semibold">
            Khách trả
          </label>
          <NumberInput
            id={`${id}-paid`}
            isSigned
            disabled={isReadOnly || draft.lines.length === 0}
            value={draft.paidAmount ?? amount}
            onChange={(paidAmount) => onChange({ ...draft, paidAmount })}
            className="w-44 font-semibold"
          />
        </div>
        {draft.customer && (
          <div className="flex items-center justify-between gap-3">
            <label htmlFor={`${id}-debt`} className="font-semibold">
              Nợ
            </label>
            <NumberInput
              id={`${id}-debt`}
              isSigned
              disabled={isReadOnly || draft.lines.length === 0}
              value={draftDebt(draft)}
              onChange={(debtAmount) => onChange({ ...draft, debtAmount })}
              className="w-44 font-semibold"
            />
          </div>
        )}
      </div>
      <div className="space-y-1.5">
        <TextField
          label="Ngày tạo đơn"
          type="datetime-local"
          disabled={isReadOnly}
          value={draft.createdAt}
          onChange={(event) => onChange({ ...draft, createdAt: event.target.value })}
        />
        {dateHint && <p className="text-xs text-zinc-600">{dateHint}</p>}
      </div>
      <TextAreaField
        label="Ghi chú"
        rows={2}
        maxLength={255}
        disabled={isReadOnly}
        value={draft.note}
        onChange={(event) => onChange({ ...draft, note: event.target.value })}
      />
    </div>
  );
}
