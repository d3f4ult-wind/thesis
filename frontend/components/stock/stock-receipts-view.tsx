"use client";

/** CÁC PHIẾU NHẬP HÀNG và nút lập phiếu mới. Phiếu đã lưu chỉ xem, gõ nhầm số lượng thì chủ kiểm kê lại món đó. */
import { useState } from "react";
import { useRouter } from "next/navigation";
import { Eye, PackagePlus, Truck } from "lucide-react";
import { useShop } from "@/components/shops/shop-context";
import { CreateReceiptSheet } from "@/components/stock/create-receipt-sheet";
import { ReceiptDetailSheet } from "@/components/stock/receipt-detail-sheet";
import { CELL_CLASS, StockPanel, type StockColumn } from "@/components/stock/stock-panel";
import { useStockQuery } from "@/components/stock/use-stock-query";
import { Button } from "@/components/ui/button";
import { CONTROL_CLASS } from "@/components/ui/field";
import { useToast } from "@/components/ui/toast";
import { findProduct } from "@/lib/products";
import { searchStockReceipts } from "@/lib/stock";
import { getSuppliers } from "@/lib/suppliers";
import { useQuery } from "@/lib/use-query";
import { cn, formatDateTime, formatNumber } from "@/lib/utils";
import type { StockReceipt } from "@/types/warehouse";

const COLUMNS: StockColumn[] = [
  { label: "Mã phiếu" },
  { label: "Thời gian", className: "hidden sm:table-cell" },
  { label: "Nhà phân phối" },
  { label: "Hàng nhập", className: "hidden md:table-cell" },
  { label: "Tổng tiền", className: "text-right" },
  { label: "Người nhập", className: "hidden lg:table-cell" },
  { label: "Thao tác", className: "text-right" },
];

const EMPTY_FILTERS = { supplierId: "", fromDate: "", toDate: "" };

/** productId có giá trị khi bấm "Nhập hàng" từ danh sách sắp hết: mở luôn phiếu mới có sẵn món đó. */
export function StockReceiptsView({ productId }: { productId: string }) {
  const { shop } = useShop();
  const router = useRouter();
  const showToast = useToast();
  const query = useStockQuery();
  const [filters, setFilters] = useState(EMPTY_FILTERS);
  const [isCreating, setIsCreating] = useState(Boolean(productId));
  const [opened, setOpened] = useState<StockReceipt | null>(null);
  const suppliers = useQuery(`suppliers:${shop.id}`, (signal) => getSuppliers(shop.id, signal));
  const initial = useQuery(`receipt-product:${shop.id}:${productId}`, async (signal) =>
    productId ? await findProduct(shop.id, productId, signal) : undefined,
  );
  const body = {
    ...query.paging,
    from_date: filters.fromDate || undefined,
    to_date: filters.toDate || undefined,
    filters: filters.supplierId
      ? [{ name: "supplier_id" as const, type: "EQUAL" as const, value: filters.supplierId }]
      : [],
  };
  const result = useQuery(`stock-receipts:${shop.id}:${JSON.stringify(body)}`, (signal) =>
    searchStockReceipts(shop.id, body, signal),
  );

  function changeFilters(changes: Partial<typeof EMPTY_FILTERS>) {
    setFilters((current) => ({ ...current, ...changes }));
    query.setPageIndex(1);
  }

  const createButton = (
    <Button onClick={() => setIsCreating(true)}>
      <PackagePlus className="size-4" strokeWidth={1.75} aria-hidden />
      Nhập hàng
    </Button>
  );

  function closeForm() {
    setIsCreating(false);
    // Bỏ tên món khỏi địa chỉ trang, để tải lại trang không tự mở phiếu lần nữa
    if (productId) router.replace(`/shops/${shop.id}/stock/receipts`);
  }

  return (
    <>
      <StockPanel
        label="Phiếu nhập hàng"
        searchLabel="Tìm mã phiếu, ghi chú, người nhập"
        errorTitle="Không tải được phiếu nhập"
        emptyIcon={Truck}
        query={query}
        result={result}
        columns={COLUMNS}
        isFiltered={Boolean(filters.supplierId || filters.fromDate || filters.toDate)}
        onClearFilters={() => changeFilters(EMPTY_FILTERS)}
        action={createButton}
        emptyAction={createButton}
        filters={
          <div className="flex shrink-0 flex-wrap items-center gap-2 border-b border-zinc-200 p-3 text-sm">
            <select
              aria-label="Nhà phân phối"
              value={filters.supplierId}
              onChange={(event) => changeFilters({ supplierId: event.target.value })}
              className={cn(CONTROL_CLASS, "max-w-56")}
            >
              <option value="">Mọi nhà phân phối</option>
              {suppliers.data?.map((supplier) => (
                <option key={supplier.id} value={supplier.id}>
                  {supplier.name}
                </option>
              ))}
            </select>
            <input
              type="date"
              aria-label="Từ ngày"
              max={filters.toDate || undefined}
              value={filters.fromDate}
              onChange={(event) => changeFilters({ fromDate: event.target.value })}
              className={CONTROL_CLASS}
            />
            <span className="text-zinc-600">đến</span>
            <input
              type="date"
              aria-label="Đến ngày"
              min={filters.fromDate || undefined}
              value={filters.toDate}
              onChange={(event) => changeFilters({ toDate: event.target.value })}
              className={CONTROL_CLASS}
            />
          </div>
        }
        emptyTitle="Chưa có phiếu nhập nào"
        emptyDescription="Nhà phân phối chở hàng tới thì lập một phiếu, kho tự cộng thêm."
        renderRow={(receipt) => (
          <tr key={receipt.id} className="hover:bg-yellow-50">
            <td className={cn(CELL_CLASS, "whitespace-nowrap")}>
              <button
                type="button"
                onClick={() => setOpened(receipt)}
                className="rounded font-mono text-xs font-medium tabular-nums hover:text-amber-700 hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
              >
                {receipt.code}
              </button>
              <div className="text-xs tabular-nums text-zinc-600 sm:hidden">{formatDateTime(receipt.created_at)}</div>
            </td>
            <td className={cn(CELL_CLASS, "hidden whitespace-nowrap tabular-nums sm:table-cell")}>
              {formatDateTime(receipt.created_at)}
            </td>
            <td className={cn(CELL_CLASS, "min-w-24 break-words sm:min-w-36")}>{receipt.supplier_name ?? "—"}</td>
            <td className={cn(CELL_CLASS, "hidden min-w-52 md:table-cell")}>
              {receipt.products.slice(0, 2).map((product) => (
                <div key={product.id} className="break-words">
                  {product.product_name}{" "}
                  <span className="tabular-nums text-zinc-600">
                    × {formatNumber(product.quantity)} {product.product_unit_name}
                  </span>
                </div>
              ))}
              {receipt.products.length > 2 && (
                <div className="text-xs text-zinc-600">và {receipt.products.length - 2} món khác</div>
              )}
              {receipt.note && <div className="break-words text-xs text-zinc-600">{receipt.note}</div>}
            </td>
            <td className={cn(CELL_CLASS, "whitespace-nowrap text-right font-medium tabular-nums")}>
              {receipt.total_amount === null ? "—" : formatNumber(receipt.total_amount)}
            </td>
            <td className={cn(CELL_CLASS, "hidden whitespace-nowrap text-zinc-600 lg:table-cell")}>
              {receipt.account_name}
            </td>
            <td className={cn(CELL_CLASS, "text-right")}>
              <Button
                variant="ghost"
                size="icon"
                title="Xem phiếu"
                aria-label={`Xem phiếu ${receipt.code}`}
                onClick={() => setOpened(receipt)}
              >
                <Eye className="size-4" strokeWidth={1.75} aria-hidden />
              </Button>
            </td>
          </tr>
        )}
      />
      {isCreating && !initial.isLoading && (
        <CreateReceiptSheet
          // Món đã ngừng hoặc không theo dõi tồn thì không nhập được, mở phiếu trống
          initialProduct={initial.data?.is_active && initial.data.has_stock ? initial.data : undefined}
          onSaved={(receipt) => {
            closeForm();
            showToast(`Đã lưu phiếu ${receipt.code}, kho đã cộng thêm.`);
            result.reload();
          }}
          onClose={closeForm}
        />
      )}
      {opened && <ReceiptDetailSheet receipt={opened} onClose={() => setOpened(null)} />}
    </>
  );
}
