/** Bán hàng: gọi API đơn hàng, và các phép tính trên giỏ hàng đang gõ. */
import { request } from "@/lib/api";
import { addQuantity, lineTotal, MAX_DOCUMENT_TOTAL, MAX_MONEY, MAX_QUANTITY } from "@/lib/money";
import { createRequestId } from "@/lib/request-id";
import type { PagedResponse, TableFilterRequest } from "@/types/paging";
import type {
  PaymentMethod,
  PaymentStatus,
  SaleOrder,
  SaleOrderCreateRequest,
  SaleOrderField,
  SaleOrderPaymentRequest,
  SaleOrderStatus,
} from "@/types/sale";
import type { Product } from "@/types/warehouse";

export interface SaleOrderSearchRequest extends TableFilterRequest<SaleOrderField> {
  /** Chỉ lấy đơn có bán sản phẩm này. */
  product_keyword?: string;
  /** Chỉ lấy đơn khách còn nợ. */
  unpaid_only?: boolean;
}

/** Giảm giá gõ theo số tiền hoặc theo phần trăm. discountPercent = null nghĩa là đang gõ theo số tiền. */
export interface Discount {
  discount: number;
  discountPercent: number | null;
}

/** Một dòng trong giỏ hàng. */
export interface OrderLine {
  productId: string;
  code: string;
  name: string;
  unitName: string;
  /** Giá niêm yết, để hiện gạch ngang khi người bán mặc cả giá khác. */
  salePrice: number;
  /** Giá bán cho khách này, sửa được. */
  price: number;
  quantity: number;
  /** Tồn lúc chọn món. null = không theo dõi tồn. */
  stock: number | null;
}

/** Giỏ hàng đang gõ. Tiền khách trả không nằm ở đây, vì chỉ nhập ở bước thanh toán. */
export interface OrderDraft extends Discount {
  requestId: string;
  lines: OrderLine[];
  customerName: string;
  customerPhone: string;
  note: string;
}

export const ORDER_STATUSES: { value: SaleOrderStatus; label: string; tone: "success" | "danger" }[] = [
  { value: "COMPLETED", label: "Hoàn thành", tone: "success" },
  { value: "CANCELLED", label: "Đã hủy", tone: "danger" },
];

export const PAYMENT_STATUSES: Record<PaymentStatus, { label: string; tone: "success" | "warning" | "danger" }> = {
  PAID: { label: "Đã trả đủ", tone: "success" },
  PARTIAL: { label: "Còn nợ", tone: "warning" },
  UNPAID: { label: "Chưa trả", tone: "danger" },
};

export const PAYMENT_METHODS: { value: PaymentMethod; label: string }[] = [
  { value: "CASH", label: "Tiền mặt" },
  { value: "TRANSFER", label: "Chuyển khoản" },
];

export function paymentMethodLabel(method: PaymentMethod): string {
  return PAYMENT_METHODS.find((item) => item.value === method)?.label ?? method;
}

function url(shopId: string, path = "") {
  return `/sale-order${path}?shop_id=${encodeURIComponent(shopId)}`;
}

export function searchSaleOrders(shopId: string, body: SaleOrderSearchRequest, signal?: AbortSignal) {
  return request<PagedResponse<SaleOrder>>(url(shopId, "/search"), { method: "POST", body, signal });
}

export function getSaleOrder(shopId: string, id: string, signal?: AbortSignal) {
  return request<SaleOrder>(url(shopId, `/${encodeURIComponent(id)}`), { signal });
}

export function createSaleOrder(shopId: string, body: SaleOrderCreateRequest) {
  return request<SaleOrder>(url(shopId), { method: "POST", body });
}

export function updatePayment(shopId: string, id: string, body: SaleOrderPaymentRequest) {
  return request<SaleOrder>(url(shopId, `/${id}/payment`), { method: "PATCH", body });
}

export function cancelSaleOrder(shopId: string, id: string, reason: string) {
  return request<SaleOrder>(url(shopId, `/${id}/cancel`), { method: "POST", body: { reason } });
}

export function createEmptyOrder(): OrderDraft {
  return {
    requestId: createRequestId(),
    lines: [],
    discount: 0,
    discountPercent: null,
    customerName: "",
    customerPhone: "",
    note: "",
  };
}

/** Bấm vào một món: chưa có trong giỏ thì thêm dòng mới, có rồi thì tăng số lượng thêm 1. */
export function addProduct(lines: OrderLine[], product: Product): OrderLine[] {
  const stock = product.has_stock ? product.stock : null;
  if (lines.some((line) => line.productId === product.id)) {
    return lines.map((line) =>
      line.productId === product.id ? { ...line, stock, quantity: addQuantity(line.quantity, 1) } : line,
    );
  }
  return [
    ...lines,
    {
      productId: product.id,
      code: product.code,
      name: product.name,
      unitName: product.unit_name,
      salePrice: product.sale_price,
      price: product.sale_price,
      quantity: 1,
      stock,
    },
  ];
}

/**
 * So giỏ hàng với danh sách sản phẩm vừa tải lại, cập nhật tồn và giá niêm yết mới.
 *
 * Đơn giá trong giỏ KHÔNG tự đổi, vì có thể đã báo giá với khách rồi. Chỉ trả về tên các món vừa đổi giá để nhắc người bán.
 */
export function syncLines(lines: OrderLine[], products: Product[]): { lines: OrderLine[]; repriced: string[] } {
  const repriced: string[] = [];
  let isChanged = false;
  const next = lines.map((line) => {
    const product = products.find((item) => item.id === line.productId);
    if (!product) return line;
    const stock = product.has_stock ? product.stock : null;
    if (stock === line.stock && product.sale_price === line.salePrice) return line;
    isChanged = true;
    if (product.sale_price !== line.salePrice && product.sale_price !== line.price) repriced.push(line.name);
    return { ...line, stock, salePrice: product.sale_price };
  });
  return { lines: isChanged ? next : lines, repriced };
}

export function toDiscount({ discount, discountPercent }: Discount, base: number): number {
  if (discountPercent === null) return discount;
  return Math.round((base * Math.round(discountPercent * 100)) / 10_000) || 0;
}

export function toPercent(discount: number, base: number): number {
  return base > 0 ? Math.round((discount / base) * 10_000) / 100 || 0 : 0;
}

export function goodsTotal(lines: OrderLine[]): number {
  return lines.reduce((total, line) => total + lineTotal(line.price, line.quantity), 0);
}

/** Khách phải trả = tổng tiền hàng - giảm giá. */
export function draftAmount(draft: OrderDraft): number {
  const total = goodsTotal(draft.lines);
  return total - toDiscount(draft, total);
}

export function lineError(line: OrderLine): string {
  if (line.quantity <= 0) return "Số lượng phải lớn hơn 0.";
  if (line.quantity > MAX_QUANTITY) return "Số lượng tối đa 1.000.000.";
  if (line.price > MAX_MONEY) return "Đơn giá tối đa 10 tỷ đồng.";
  return "";
}

/** Câu lỗi đầu tiên của giỏ hàng, giỏ hợp lệ thì trả chuỗi rỗng. */
export function draftError(draft: OrderDraft): string {
  if (draft.lines.length === 0) return "Vui lòng chọn ít nhất một sản phẩm.";
  const invalid = draft.lines.find(lineError);
  if (invalid) return `${invalid.name}: ${lineError(invalid)}`;
  if (draftAmount(draft) < 0) return "Giảm giá không được lớn hơn tổng tiền hàng.";
  if (goodsTotal(draft.lines) > MAX_DOCUMENT_TOTAL) return "Tổng tiền quá lớn, vui lòng kiểm tra lại giá và số lượng.";
  return "";
}

/** Đổi giỏ hàng thành dữ liệu gửi máy chủ. Không gửi tổng tiền: máy chủ tự tính lại, không tin số của giao diện. */
export function toCreateRequest(
  draft: OrderDraft,
  payment: { method: PaymentMethod; paid: number },
  allowNegativeStock: boolean,
): SaleOrderCreateRequest {
  return {
    products: draft.lines.map((line) => ({
      product_id: line.productId,
      product_quantity: line.quantity,
      product_unit_price: line.price,
    })),
    discount: toDiscount(draft, goodsTotal(draft.lines)),
    payment_method: payment.method,
    paid_amount: payment.paid,
    customer_name: draft.customerName.trim(),
    customer_phone: draft.customerPhone.trim(),
    note: draft.note.trim(),
    client_request_id: draft.requestId,
    allow_negative_stock: allowNegativeStock,
  };
}

export function printUrl(shopId: string, orderId: string): string {
  return `/print/order?shop_id=${encodeURIComponent(shopId)}&id=${encodeURIComponent(orderId)}`;
}
