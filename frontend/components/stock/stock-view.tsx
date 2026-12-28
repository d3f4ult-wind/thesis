"use client";

/**
 * TỒN KHO HIỆN TẠI. Bấm tên món để xem sổ kho của món đó: vì sao còn đúng con số này.
 * Chủ thấy thêm công tắc "Theo dõi tồn", tắt cho thứ không đếm được như công lắp đặt.
 */
import { Fragment, useState } from "react";
import Link from "next/link";
import { ChevronDown, ChevronRight, CornerDownRight } from "lucide-react";
import { useShop } from "@/components/shops/shop-context";
import { StockHistorySheet } from "@/components/stock/stock-history-sheet";
import { CELL_CLASS, StockPanel, type StockColumn } from "@/components/stock/stock-panel";
import { StockStatus } from "@/components/stock/stock-status";
import { useStockQuery } from "@/components/stock/use-stock-query";
import { useStockRows } from "@/components/stock/use-stock-rows";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { Switch } from "@/components/ui/switch";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { updateStockStatus } from "@/lib/products";
import { isLowStock } from "@/lib/stock";
import { cn, formatNumber } from "@/lib/utils";
import type { StockItem } from "@/types/warehouse";

const COLUMNS: StockColumn[] = [
  { label: "Sản phẩm" },
  { label: "Đơn vị" },
  { label: "Tồn kho", className: "text-right" },
  { label: "Ngưỡng sắp hết", className: "text-right" },
  { label: "Trạng thái" },
];
const MANAGER_COLUMNS: StockColumn[] = [...COLUMNS, { label: "Theo dõi tồn", className: "text-center" }];

export function StockView() {
  const { shop, isManager } = useShop();
  const showToast = useToast();
  const query = useStockQuery();
  const [isLowOnly, setIsLowOnly] = useState(false);
  const [selected, setSelected] = useState<StockItem | null>(null);
  const [disabling, setDisabling] = useState<StockItem | null>(null);
  const [toggledIds, setToggledIds] = useState<string[]>([]);
  const [savingIds, setSavingIds] = useState<string[]>([]);
  const result = useStockRows(shop.id, query.paging, isLowOnly);
  const isSearching = Boolean(query.paging.keyword);

  function isExpanded(id: string) {
    return isSearching !== toggledIds.includes(id);
  }

  function handleExpand(id: string) {
    setToggledIds((current) => (current.includes(id) ? current.filter((item) => item !== id) : [...current, id]));
  }

  async function saveStatus(item: StockItem, hasStock: boolean) {
    setSavingIds((current) => [...current, item.product_id]);
    try {
      await updateStockStatus(shop.id, item.product_id, hasStock);
      showToast(`Đã ${hasStock ? "bật" : "tắt"} theo dõi tồn ${item.product_name}.`);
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
                title="Xem sổ kho của món này"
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
        <td className={cn(CELL_CLASS, "text-zinc-600")}>{item.unit_name}</td>
        <td
          className={cn(
            CELL_CLASS,
            "text-right font-medium tabular-nums",
            item.has_stock && item.stock <= 0 && "text-rose-700",
          )}
        >
          {item.has_stock ? formatNumber(item.stock) : "—"}
        </td>
        <td className={cn(CELL_CLASS, "text-right tabular-nums text-zinc-600")}>
          {item.has_stock ? formatNumber(item.min_stock) : "—"}
        </td>
        <td className={cn(CELL_CLASS, "whitespace-nowrap")}>
          <StockStatus item={item} />
          {isLowStock(item) && (
            <Link
              href={`/shops/${shop.id}/stock/receipts?product=${item.product_id}`}
              aria-label={`Nhập hàng ${item.product_name}`}
              className="ml-2 rounded text-xs font-medium text-amber-700 hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
            >
              Nhập hàng
            </Link>
          )}
        </td>
        {isManager && (
          <td className={cn(CELL_CLASS, "text-center")}>
            <Switch
              label={`Theo dõi tồn ${item.product_name}`}
              checked={item.has_stock}
              disabled={result.isLoading || savingIds.includes(item.product_id)}
              onChange={(hasStock) => (hasStock ? void saveStatus(item, true) : setDisabling(item))}
            />
          </td>
        )}
      </tr>
    );
  }

  return (
    <>
      <StockPanel
        label="Tồn kho sản phẩm"
        query={query}
        result={result}
        columns={isManager ? MANAGER_COLUMNS : COLUMNS}
        isFiltered={isLowOnly}
        onClearFilters={() => setIsLowOnly(false)}
        action={
          <label
            className={cn(
              "flex h-10 shrink-0 cursor-pointer items-center gap-2 rounded-lg border px-3 text-sm has-focus-visible:ring-2 has-focus-visible:ring-yellow-500",
              isLowOnly
                ? "border-yellow-500 bg-yellow-100/70 font-medium text-yellow-800"
                : "border-zinc-200 text-zinc-600 hover:bg-zinc-50",
            )}
          >
            <input
              type="checkbox"
              checked={isLowOnly}
              onChange={(event) => {
                setIsLowOnly(event.target.checked);
                query.setPageIndex(1);
              }}
              className="size-4 accent-yellow-500"
            />
            Hết và sắp hết
          </label>
        }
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
      {disabling && (
        <ConfirmDialog
          title="Tắt theo dõi tồn"
          description={`Sau khi tắt, bán ${disabling.product_name} sẽ không trừ kho và không cảnh báo thiếu hàng nữa. Chỉ nên tắt cho thứ không đếm được, ví dụ công lắp đặt.`}
          confirmLabel="Tắt theo dõi"
          isDangerous
          onConfirm={async () => {
            await saveStatus(disabling, false);
            setDisabling(null);
          }}
          onClose={() => setDisabling(null)}
        />
      )}
    </>
  );
}
