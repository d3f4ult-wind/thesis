import { request } from "@/lib/api";
import { fromDateTimeInput, toDateTimeInput } from "@/lib/utils";
import type { PagedResponse, TableFilterRequest } from "@/types/paging";
import type {
  SaleOrder,
  SaleOrderCreateRequest,
  SaleOrderField,
  SaleOrderProduct,
  SaleOrderStatus,
  SaleOrderUpdateRequest,
} from "@/types/sale";
import type { Product } from "@/types/warehouse";

export type SaleOrderBulkAction = "confirm" | "cancel" | "delete";

export interface SaleOrderSearchRequest extends TableFilterRequest<SaleOrderField> {
  product_keyword?: string;
}

export interface Discount {
  discount: number;
  discountPercent: number | null;
}

export interface OrderLine extends Discount {
  key: string;
  id?: string;
  productId: string | null;
  code: string;
  name: string;
  price: number;
  quantity: number;
  stock: number | null;
}

export interface OrderCustomer {
  id: string;
  code: string;
  name: string;
}

export interface OrderDraft extends Discount {
  lines: OrderLine[];
  customer: OrderCustomer | null;
  paidAmount: number | null;
  debtAmount: number | null;
  note: string;
  createdAt: string;
}

export const EMPTY_ORDER: OrderDraft = {
  lines: [],
  customer: null,
  discount: 0,
  discountPercent: null,
  paidAmount: null,
  debtAmount: null,
  note: "",
  createdAt: "",
};
export const MAX_QUANTITY = 1_000_000_000;

export const ORDER_STATUSES: { value: SaleOrderStatus; label: string; tone: "warning" | "success" | "danger" }[] = [
  { value: "PENDING", label: "Chờ xác nhận", tone: "warning" },
  { value: "PAID", label: "Đã thanh toán", tone: "success" },
  { value: "CANCELLED", label: "Đã hủy", tone: "danger" },
];

function url(shopId: string, path = "") {
  return `/sale-order${path}?shop_id=${encodeURIComponent(shopId)}`;
}

export function searchSaleOrders(shopId: string, body: SaleOrderSearchRequest, signal?: AbortSignal) {
  return request<PagedResponse<SaleOrder>>(url(shopId, "/search"), { method: "POST", body, signal });
}

export function createSaleOrder(shopId: string, body: SaleOrderCreateRequest) {
  return request<SaleOrder>(url(shopId), { method: "POST", body });
}

export function updateSaleOrder(shopId: string, id: string, body: SaleOrderUpdateRequest) {
  return request<SaleOrder>(url(shopId, `/${id}`), { method: "PATCH", body });
}

export function runSaleOrderAction(shopId: string, action: SaleOrderBulkAction, ids: string[]) {
  return request<boolean>(url(shopId, `/${action}`), { method: "POST", body: { ids } });
}

function toLine(product: SaleOrderProduct): OrderLine {
  return {
    key: product.id,
    id: product.id,
    productId: product.product_id,
    code: product.product_code,
    name: product.product_name,
    price: product.product_sale_price,
    quantity: product.product_quantity,
    discount: product.product_discount,
    discountPercent: null,
    stock: null,
  };
}

export function toDraft(order: SaleOrder): OrderDraft {
  return {
    lines: order.products.map(toLine),
    customer: order.customer_id
      ? { id: order.customer_id, code: order.customer_code ?? "", name: order.customer_name ?? "" }
      : null,
    discount: order.discount,
    discountPercent: null,
    paidAmount: order.paid_amount === orderAmount(order) ? null : order.paid_amount,
    debtAmount:
      !order.customer_id || order.debt_amount === orderAmount(order) - order.paid_amount ? null : order.debt_amount,
    note: order.note ?? "",
    createdAt: toDateTimeInput(order.created_at),
  };
}

export function addProduct(lines: OrderLine[], product: Product, savedProducts: SaleOrderProduct[] = []): OrderLine[] {
  if (lines.some((line) => line.productId === product.id)) {
    return lines.map((line) => (line.productId === product.id ? { ...line, quantity: line.quantity + 1 } : line));
  }
  const saved = savedProducts.find((item) => item.product_id === product.id);
  if (saved) return [...lines, { ...toLine(saved), quantity: 1, discount: 0 }];
  return [
    ...lines,
    {
      key: product.id,
      productId: product.id,
      code: product.code,
      name: product.name,
      price: product.sale_price,
      quantity: 1,
      discount: 0,
      discountPercent: null,
      stock: product.has_stock ? product.stock : null,
    },
  ];
}

export function toDiscount({ discount, discountPercent }: Discount, base: number): number {
  if (discountPercent === null) return discount;
  return Math.round((base * Math.round(discountPercent * 100)) / 10_000) || 0;
}

export function toPercent(discount: number, base: number): number {
  return base > 0 ? Math.round((discount / base) * 10_000) / 100 || 0 : 0;
}

export function lineTotal(line: OrderLine): number {
  const price = line.price * line.quantity;
  return price - toDiscount(line, price);
}

export function goodsTotal(lines: OrderLine[]): number {
  return lines.reduce((total, line) => total + lineTotal(line), 0);
}

export function draftAmount(draft: OrderDraft): number {
  const total = goodsTotal(draft.lines);
  return total - toDiscount(draft, total);
}

export function draftDebt(draft: OrderDraft): number {
  if (!draft.customer) return 0;
  const amount = draftAmount(draft);
  return draft.debtAmount ?? amount - (draft.paidAmount ?? amount);
}

export function orderAmount(order: SaleOrder): number {
  return goodsTotal(order.products.map(toLine)) - order.discount;
}

export function lineError(line: OrderLine): string {
  if (line.quantity < 1 || line.quantity > MAX_QUANTITY) return "Số lượng phải từ 1 đến 1.000.000.000.";
  if (line.discountPercent !== null && line.discountPercent > 100) return "Giảm giá không được vượt quá 100%.";
  if (lineTotal(line) < 0) return "Giảm giá vượt quá thành tiền.";
  return "";
}

export function draftError(draft: OrderDraft): string {
  if (draft.lines.length === 0) return "Vui lòng chọn ít nhất một sản phẩm.";
  const invalid = draft.lines.find(lineError);
  if (invalid) return `${invalid.name}: ${lineError(invalid)}`;
  if (draft.createdAt && !/^\d{4}-/.test(draft.createdAt)) return "Năm của ngày tạo đơn phải từ 1 đến 9999.";
  const amount = draftAmount(draft);
  if (amount < 0) return "Giảm giá đơn không được lớn hơn tổng tiền hàng.";
  if (!Number.isSafeInteger(goodsTotal(draft.lines)) || !Number.isSafeInteger(amount)) {
    return "Giá trị đơn hàng vượt quá giới hạn cho phép.";
  }
  return "";
}

export function toRequest(draft: OrderDraft): SaleOrderUpdateRequest {
  return {
    products: draft.lines.map((line) => ({
      ...(line.id ? { id: line.id } : { product_id: line.productId ?? undefined }),
      product_quantity: line.quantity,
      product_discount: toDiscount(line, line.price * line.quantity),
    })),
    discount: toDiscount(draft, goodsTotal(draft.lines)),
    paid_amount: draft.paidAmount ?? draftAmount(draft),
    debt_amount: draftDebt(draft),
    customer_id: draft.customer?.id ?? null,
    note: draft.note.trim(),
    created_at: draft.createdAt ? fromDateTimeInput(draft.createdAt) : undefined,
  };
}
