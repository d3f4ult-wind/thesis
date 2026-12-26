"use client";

import { useState } from "react";
import { useShop } from "@/components/shops/shop-context";
import { CELL_CLASS, StockPanel, type StockColumn } from "@/components/stock/stock-panel";
import { useStockQuery } from "@/components/stock/use-stock-query";
import { Button } from "@/components/ui/button";
import { CONTROL_CLASS } from "@/components/ui/field";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { adjustStock, parseQuantity, sanitizeQuantity, searchStock, STOCK_ENABLED, StockChangedError } from "@/lib/stock";
import { useQuery } from "@/lib/use-query";
import { cn, formatNumber } from "@/lib/utils";
import type { StockItem } from "@/types/warehouse";

const COLUMNS: StockColumn[] = [
  { label: "Sản phẩm" },
  { label: "Đơn vị" },
  { label: "Tồn hiện tại", className: "text-right" },
  { label: "Tồn thực tế", className: "text-right" },
  { label: "Chênh lệch", className: "text-right" },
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
  const [isSubmitting, setIsSubmitting] = useState(false);
  const target = parseQuantity(value);
  const difference = target === null ? 0 : target - item.stock;

  async function handleSave() {
    if (target === null || difference === 0 || isSubmitting) return;
    setIsSubmitting(true);
    try {
      await adjustStock(shopId, item.product_id, item.stock, target);
      showToast(`Đã cập nhật tồn kho ${item.product_name}.`);
      onChanged();
    } catch (cause) {
      showToast(errorMessage(cause), "error");
      if (cause instanceof StockChangedError) onChanged();
      setIsSubmitting(false);
    }
  }

  return (
    <tr className="hover:bg-yellow-50">
      <td className={cn(CELL_CLASS, "min-w-52")}>
        <div className="break-words font-medium">{item.product_name}</div>
        <div className="font-mono text-xs tabular-nums text-zinc-600">{item.product_code}</div>
      </td>
      <td className={cn(CELL_CLASS, "text-zinc-600")}>{item.unit_name ?? "—"}</td>
      <td className={cn(CELL_CLASS, "text-right font-medium tabular-nums")}>{formatNumber(item.stock)}</td>
      <td className={cn(CELL_CLASS, "text-right")}>
        <input
          autoComplete="off"
          aria-label={`Tồn thực tế của ${item.product_name}`}
          placeholder={String(item.stock)}
          value={value}
          disabled={isSubmitting}
          onChange={(event) => setValue(sanitizeQuantity(event.target.value))}
          onKeyDown={(event) => {
            if (event.key === "Enter") handleSave();
          }}
          className={cn(CONTROL_CLASS, "h-9 w-32 text-right tabular-nums")}
        />
      </td>
      <td
        className={cn(
          CELL_CLASS,
          "text-right font-medium tabular-nums",
          difference > 0 ? "text-emerald-700" : difference < 0 ? "text-rose-700" : "text-zinc-600",
        )}
      >
        {difference === 0 ? "—" : `${difference > 0 ? "+" : ""}${formatNumber(difference)}`}
      </td>
      <td className={cn(CELL_CLASS, "text-right")}>
        <Button
          className="h-9 px-3"
          loading={isSubmitting}
          disabled={target === null || difference === 0}
          aria-label={`Lưu tồn kho ${item.product_name}`}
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
  const result = useQuery(`stock:${shop.id}:${JSON.stringify(query.paging)}`, (signal) =>
    searchStock(shop.id, { filters: [STOCK_ENABLED], ...query.paging }, signal),
  );

  return (
    <StockPanel
      label="Điều chỉnh kho"
      query={query}
      result={result}
      columns={COLUMNS}
      emptyTitle="Chưa có sản phẩm nào bật tồn kho"
      emptyDescription="Bật tồn kho trong thông tin sản phẩm để điều chỉnh ở đây."
      renderRow={(item) => (
        <AdjustRow key={`${item.product_id}:${item.stock}`} shopId={shop.id} item={item} onChanged={result.reload} />
      )}
    />
  );
}
