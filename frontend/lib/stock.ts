/** Kho: xem tồn, sổ kho, nhập hàng, kiểm kê. */
import { request } from "@/lib/api";
import type { FilterItem, PagedResponse, TableFilterRequest } from "@/types/paging";
import type {
  ProductField,
  StockAdjustRequest,
  StockHistory,
  StockHistoryField,
  StockItem,
  StockReceipt,
  StockReceiptCreateRequest,
  StockReceiptField,
  StockType,
} from "@/types/warehouse";

/** Hai điều kiện lọc hay dùng: món có theo dõi tồn, và món đang kinh doanh. */
export const STOCK_ENABLED: FilterItem<ProductField> = { name: "has_stock", type: "EQUAL", value: "true" };
export const PRODUCT_ACTIVE: FilterItem<ProductField> = { name: "is_active", type: "EQUAL", value: "true" };

export const STOCK_TYPES: { value: StockType; label: string; tone: "success" | "warning" | "info" | "neutral" }[] = [
  { value: "SALE", label: "Bán hàng", tone: "neutral" },
  { value: "SALE_CANCEL", label: "Hủy đơn", tone: "warning" },
  { value: "RECEIPT", label: "Nhập hàng", tone: "success" },
  { value: "ADJUST", label: "Kiểm kê", tone: "info" },
  { value: "OPENING", label: "Tồn ban đầu", tone: "neutral" },
];

export interface StockSearchRequest extends TableFilterRequest<ProductField> {
  /** Chỉ lấy món hết hoặc sắp hết hàng. */
  low_stock_only?: boolean;
}

function url(shopId: string, path: string) {
  return `/stock${path}?shop_id=${encodeURIComponent(shopId)}`;
}

export function searchStock(shopId: string, body: StockSearchRequest, signal?: AbortSignal) {
  return request<PagedResponse<StockItem>>(url(shopId, "/search"), { method: "POST", body, signal });
}

export function searchStockHistory(
  shopId: string,
  body: TableFilterRequest<StockHistoryField>,
  signal?: AbortSignal,
) {
  return request<PagedResponse<StockHistory>>(url(shopId, "/history/search"), { method: "POST", body, signal });
}

export function searchStockReceipts(
  shopId: string,
  body: TableFilterRequest<StockReceiptField>,
  signal?: AbortSignal,
) {
  return request<PagedResponse<StockReceipt>>(url(shopId, "/receipt/search"), { method: "POST", body, signal });
}

export function createStockReceipt(shopId: string, body: StockReceiptCreateRequest) {
  return request<StockReceipt>(url(shopId, "/receipt"), { method: "POST", body });
}

/** Kiểm kê: gửi số đếm được, máy chủ tự tính số chênh. */
export function adjustStock(shopId: string, body: StockAdjustRequest) {
  return request<StockHistory>(url(shopId, "/adjust"), { method: "POST", body });
}

export function isLowStock(item: { has_stock: boolean; stock: number; min_stock: number }): boolean {
  return item.has_stock && item.stock <= item.min_stock;
}

/** Bỏ ký tự lạ khi gõ số lượng, giữ tối đa 7 chữ số và 2 số lẻ. Gõ dấu chấm hay dấu phẩy đều được: "2.5" thành "2,5". */
export function sanitizeQuantity(value: string): string {
  const [whole, ...rest] = value.split(/[.,]/);
  const integer = whole.replace(/\D/g, "").slice(0, 7);
  if (rest.length === 0) return integer;
  return `${integer || "0"},${rest.join("").replace(/\D/g, "").slice(0, 2)}`;
}

/** "2,5" -> 2.5. Để trống hoặc gõ dở dang ("2,") thì trả null. */
export function parseQuantity(value: string): number | null {
  return /^\d+(,\d{1,2})?$/.test(value) ? Number(value.replace(",", ".")) : null;
}

/** 2.5 -> "2,5" để đặt vào ô nhập. */
export function toQuantityText(value: number): string {
  return String(value).replace(".", ",");
}
