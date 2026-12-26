import { ApiError, request } from "@/lib/api";
import { formatNumber } from "@/lib/utils";
import type { FilterItem, PagedResponse, TableFilterRequest } from "@/types/paging";
import type { ProductField, StockCreateRequest, StockItem, StockSlip, StockSlipField } from "@/types/warehouse";

export type StockKind = "import" | "export";

export const MAX_STOCK_AMOUNT = 1_000_000_000;
export const STOCK_ENABLED: FilterItem<ProductField> = { name: "has_stock", type: "EQUAL", value: "true" };
const ADJUST_NOTE = "Điều chỉnh kho";

export class StockChangedError extends ApiError {
  constructor(readonly currentStock: number) {
    super(409, `Tồn kho vừa được thay đổi thành ${formatNumber(currentStock)}. Vui lòng kiểm tra rồi lưu lại.`);
  }
}

function url(shopId: string, path: string) {
  return `/stock${path}?shop_id=${encodeURIComponent(shopId)}`;
}

export function searchStock(shopId: string, body: TableFilterRequest<ProductField>, signal?: AbortSignal) {
  return request<PagedResponse<StockItem>>(url(shopId, "/search"), { method: "POST", body, signal });
}

export function searchStockSlips(shopId: string, body: TableFilterRequest<StockSlipField>, signal?: AbortSignal) {
  return request<PagedResponse<StockSlip>>(url(shopId, "/history/search"), { method: "POST", body, signal });
}

export function createStockSlip(shopId: string, kind: StockKind, body: StockCreateRequest) {
  return request<StockSlip>(url(shopId, `/${kind}`), { method: "POST", body });
}

export function deleteStockSlip(shopId: string, id: string) {
  return request<boolean>(url(shopId, `/${id}`), { method: "DELETE" });
}

export function deleteStockSlips(shopId: string, ids: string[]) {
  return request<boolean>(url(shopId, "/delete"), { method: "POST", body: { ids } });
}

export async function adjustStock(shopId: string, productId: string, expectedStock: number, targetStock: number) {
  const page = await searchStock(shopId, {
    filters: [{ name: "id", type: "EQUAL", value: productId }, STOCK_ENABLED],
    page_index: 1,
    page_size: 1,
  });
  const item = page.items[0];
  if (!item) throw new ApiError(404, "Sản phẩm không còn tồn tại hoặc đã tắt tồn kho.");
  if (item.stock !== expectedStock) throw new StockChangedError(item.stock);

  const difference = targetStock - expectedStock;
  if (difference === 0) return;
  if (Math.abs(difference) > MAX_STOCK_AMOUNT) {
    throw new ApiError(400, `Mỗi lần chỉ được thay đổi tối đa ${formatNumber(MAX_STOCK_AMOUNT)}.`);
  }
  await createStockSlip(shopId, difference > 0 ? "import" : "export", {
    product_id: productId,
    amount: Math.abs(difference),
    note: ADJUST_NOTE,
  });
}

export function sanitizeQuantity(value: string): string {
  const digits = value.replace(/\D/g, "").slice(0, 10);
  return value.trim().startsWith("-") ? `-${digits}` : digits;
}

export function parseQuantity(value: string): number | null {
  return /^-?\d+$/.test(value) ? Number(value) : null;
}
