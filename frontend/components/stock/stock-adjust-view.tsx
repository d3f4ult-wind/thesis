"use client";

/**
 * KIỂM KÊ CẢ KHO: đi dọc kệ hàng, đếm món nào gõ số món đó rồi bấm Lưu (hoặc Enter) là xong một món.
 * Mỗi món lưu riêng nên đang đếm dở mà nghỉ thì các món đã lưu vẫn còn.
 */
import { useState } from "react";
import { useShop } from "@/components/shops/shop-context";
import { CELL_CLASS, StockPanel, type StockColumn } from "@/components/stock/stock-panel";
import { useStockQuery } from "@/components/stock/use-stock-query";
import { Button } from "@/components/ui/button";
import { CONTROL_CLASS } from "@/components/ui/field";
import { useToast } from "@/components/ui/toast";
import { errorMessage, isConflict } from "@/lib/api";
import { adjustStock, parseQuantity, PRODUCT_ACTIVE, sanitizeQuantity, searchStock, STOCK_ENABLED } from "@/lib/stock";
import { useQuery } from "@/lib/use-query";
import { cn, formatNumber } from "@/lib/utils";
import type { StockItem } from "@/types/warehouse";

/** Kiểm kê hay làm bằng điện thoại, vừa đi vừa đếm. Màn hình nhỏ chỉ giữ tên, tồn, ô gõ số và nút Lưu. */
const COLUMNS: StockColumn[] = [
  { label: "Sản phẩm" },
  { label: "Đơn vị", className: "hidden md:table-cell" },
  { label: "Trên máy", className: "text-right" },
  { label: "Đếm được", className: "text-right" },
  { label: "Thừa / thiếu", className: "hidden text-right md:table-cell" },
  { label: "Ghi chú", className: "hidden md:table-cell" },
  { label: "Thao tác", className: "text-right" },
];

interface AdjustRowProps {
  shopId: string;
  item: StockItem;
  onChanged: () => void;
}

function AdjustRow({ shopId, item, onChanged }: AdjustRowProps) {
  const showToast = useToast();
  const [value, setValue] = useState("");
  const [note, setNote] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const actual = parseQuantity(value);
  const difference = actual === null ? 0 : Math.round((actual - item.stock) * 100) / 100;

  async function handleSave() {
    if (actual === null || difference === 0 || isSubmitting) return;
    setIsSubmitting(true);
    try {
      await adjustStock(shopId, {
        product_id: item.product_id,
        actual_stock: actual,
        expected_stock: item.stock,
        note: note.trim(),
      });
      showToast(`Đã kiểm kê ${item.product_name}.`);
      onChanged();
    } catch (cause) {
      showToast(errorMessage(cause), "error");
      // Máy khác vừa bán món này: tải lại để hiện tồn mới rồi đếm lại
      if (isConflict(cause)) onChanged();
      setIsSubmitting(false);
    }
  }

  const differenceText =
    actual === null ? "" : difference === 0 ? "Khớp" : `${difference > 0 ? "+" : ""}${formatNumber(difference)}`;
  const differenceTone = difference > 0 ? "text-emerald-700" : difference < 0 ? "text-rose-700" : "text-zinc-600";

  function handleKeyDown(event: React.KeyboardEvent) {
    if (event.key === "Enter") void handleSave();
  }

  return (
    <tr className="hover:bg-yellow-50">
      <td className={cn(CELL_CLASS, "min-w-28 md:min-w-52")}>
        <div className="break-words font-medium">{item.product_name}</div>
        <div className="font-mono text-xs tabular-nums text-zinc-600">{item.product_code}</div>
      </td>
      <td className={cn(CELL_CLASS, "hidden text-zinc-600 md:table-cell")}>{item.unit_name}</td>
      <td className={cn(CELL_CLASS, "text-right font-medium tabular-nums", item.stock < 0 && "text-rose-700")}>
        {formatNumber(item.stock)}
        <div className="text-xs font-normal text-zinc-600 md:hidden">{item.unit_name}</div>
      </td>
      <td className={cn(CELL_CLASS, "text-right")}>
        <input
          autoComplete="off"
          inputMode="decimal"
          aria-label={`Số đếm được của ${item.product_name}`}
          value={value}
          disabled={isSubmitting}
          onChange={(event) => setValue(sanitizeQuantity(event.target.value))}
          onKeyDown={handleKeyDown}
          className={cn(CONTROL_CLASS, "h-9 w-20 px-2 text-right tabular-nums md:w-28")}
        />
        <div className={cn("text-xs font-medium tabular-nums md:hidden", differenceTone)}>{differenceText}</div>
      </td>
      <td
        className={cn(
          CELL_CLASS,
          "hidden whitespace-nowrap text-right font-medium tabular-nums md:table-cell",
          differenceTone,
        )}
      >
        {differenceText || "—"}
      </td>
      <td className={cn(CELL_CLASS, "hidden md:table-cell")}>
        <input
          autoComplete="off"
          aria-label={`Ghi chú kiểm kê ${item.product_name}`}
          placeholder="Ví dụ: vỡ, hỏng"
          maxLength={255}
          value={note}
          disabled={isSubmitting}
          onChange={(event) => setNote(event.target.value)}
          onKeyDown={handleKeyDown}
          className={cn(CONTROL_CLASS, "h-9 w-full min-w-36")}
        />
      </td>
      <td className={cn(CELL_CLASS, "text-right")}>
        <Button
          className="h-9 px-3"
          loading={isSubmitting}
          disabled={actual === null || difference === 0}
          aria-label={`Lưu kiểm kê ${item.product_name}`}
          onClick={handleSave}
        >
          Lưu
        </Button>
      </td>
    </tr>
  );
}

export function StockAdjustView() {
  const { shop } = useShop();
  const query = useStockQuery();
  const result = useQuery(`stock-adjust:${shop.id}:${JSON.stringify(query.paging)}`, (signal) =>
    searchStock(shop.id, { filters: [STOCK_ENABLED, PRODUCT_ACTIVE], ...query.paging }, signal),
  );

  return (
    <StockPanel
      label="Kiểm kê"
      query={query}
      result={result}
      columns={COLUMNS}
      emptyTitle="Chưa có sản phẩm nào theo dõi tồn"
      emptyDescription="Bật theo dõi tồn trong thông tin sản phẩm để kiểm kê ở đây."
      renderRow={(item) => (
        <AdjustRow key={`${item.product_id}:${item.stock}`} shopId={shop.id} item={item} onChanged={result.reload} />
      )}
    />
  );
}
