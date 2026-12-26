"use client";

import { Fragment, useState } from "react";
import { ChevronDown, ChevronRight, CornerDownRight } from "lucide-react";
import { useShop } from "@/components/shops/shop-context";
import { StockHistorySheet } from "@/components/stock/stock-history-sheet";
import { CELL_CLASS, StockPanel, type StockColumn } from "@/components/stock/stock-panel";
import { StockStatus } from "@/components/stock/stock-status";
import { useStockQuery } from "@/components/stock/use-stock-query";
import { useStockRows } from "@/components/stock/use-stock-rows";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Switch } from "@/components/ui/switch";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { updateStockStatus } from "@/lib/products";
import { cn, formatNumber } from "@/lib/utils";
import type { StockItem } from "@/types/warehouse";

const COLUMNS: StockColumn[] = [
  { label: "Sản phẩm" },
  { label: "Đơn vị" },
  { label: "Tồn kho", className: "text-right" },
  { label: "Tối thiểu", className: "text-right" },
  { label: "Tối đa", className: "text-right" },
  { label: "Trạng thái" },
  { label: "Quản lý tồn", className: "text-center" },
];

function formatStock(item: StockItem, value: number | null) {
  return !item.has_stock || value === null ? "—" : formatNumber(value);
}

export function StockView() {
  const { shop } = useShop();
  const showToast = useToast();
  const query = useStockQuery();
  const [selected, setSelected] = useState<StockItem | null>(null);
  const [toggledIds, setToggledIds] = useState<string[]>([]);
  const [savingIds, setSavingIds] = useState<string[]>([]);
  const result = useStockRows(shop.id, query.paging);
  const isSearching = Boolean(query.paging.keyword);

  function isExpanded(id: string) {
    return isSearching !== toggledIds.includes(id);
  }

  function handleExpand(id: string) {
    setToggledIds((current) => (current.includes(id) ? current.filter((item) => item !== id) : [...current, id]));
  }

  async function handleStatus(item: StockItem, hasStock: boolean) {
    setSavingIds((current) => [...current, item.product_id]);
    try {
      await updateStockStatus(shop.id, item.product_id, hasStock);
      showToast(`Đã ${hasStock ? "bật" : "tắt"} tồn kho ${item.product_name}.`);
      result.reload();
    } catch (cause) {
      showToast(errorMessage(cause), "error");
    } finally {
      setSavingIds((current) => current.filter((id) => id !== item.product_id));
    }
  }

  function renderItem(item: StockItem, variantCount: number, isNested: boolean) {
    const isOpen = isExpanded(item.product_id);
    const ToggleIcon = isOpen ? ChevronDown : ChevronRight;
    return (
      <tr key={item.product_id} className={cn("hover:bg-yellow-50", isNested && "bg-zinc-50/70")}>
        <td className={cn(CELL_CLASS, "min-w-52")}>
          <div className={cn("flex items-center gap-2", isNested && "pl-10")}>
            {isNested ? (
              <CornerDownRight className="size-4 shrink-0 text-zinc-400" strokeWidth={1.75} aria-hidden />
            ) : variantCount > 0 ? (
              <Button
                variant="ghost"
                size="icon"
                className="size-8"
                aria-expanded={isOpen}
                aria-label={`${isOpen ? "Thu gọn" : "Mở rộng"} biến thể của ${item.product_name}`}
                onClick={() => handleExpand(item.product_id)}
              >
                <ToggleIcon className="size-4" strokeWidth={1.75} aria-hidden />
              </Button>
            ) : (
              <span className="w-8 shrink-0" />
            )}
            <div className="min-w-0">
              <button
                type="button"
                title="Xem lịch sử kho"
                onClick={() => setSelected(item)}
                className="break-words rounded text-left font-medium hover:text-amber-700 hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
              >
                {item.product_name}
              </button>{" "}
              {variantCount > 0 && <Badge tone="neutral">{variantCount} biến thể</Badge>}
              {!isNested && item.parent_id && <Badge tone="info">Biến thể</Badge>}
              <div className="font-mono text-xs tabular-nums text-zinc-600">{item.product_code}</div>
            </div>
          </div>
        </td>
        <td className={cn(CELL_CLASS, "text-zinc-600")}>{item.unit_name ?? "—"}</td>
        <td
          className={cn(
            CELL_CLASS,
            "text-right font-medium tabular-nums",
            item.has_stock && item.stock <= 0 && "text-rose-700",
          )}
        >
          {formatStock(item, item.stock)}
        </td>
        <td className={cn(CELL_CLASS, "text-right tabular-nums text-zinc-600")}>{formatStock(item, item.min_stock)}</td>
        <td className={cn(CELL_CLASS, "text-right tabular-nums text-zinc-600")}>{formatStock(item, item.max_stock)}</td>
        <td className={CELL_CLASS}>
          <StockStatus item={item} />
        </td>
        <td className={cn(CELL_CLASS, "text-center")}>
          <Switch
            label={`Quản lý tồn kho ${item.product_name}`}
            checked={item.has_stock}
            disabled={result.isLoading || savingIds.includes(item.product_id)}
            onChange={(hasStock) => handleStatus(item, hasStock)}
          />
        </td>
      </tr>
    );
  }

  return (
    <>
      <StockPanel
        label="Tồn kho sản phẩm"
        query={query}
        result={result}
        columns={COLUMNS}
        emptyTitle="Chưa có sản phẩm nào"
        emptyDescription="Thêm sản phẩm cho cửa hàng để theo dõi tồn kho ở đây."
        renderRow={({ item, variants }) => (
          <Fragment key={item.product_id}>
            {renderItem(item, variants.length, false)}
            {isExpanded(item.product_id) && variants.map((variant) => renderItem(variant, 0, true))}
          </Fragment>
        )}
      />
      {selected && <StockHistorySheet shopId={shop.id} item={selected} onClose={() => setSelected(null)} />}
    </>
  );
}
