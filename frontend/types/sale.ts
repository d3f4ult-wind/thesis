/** Đơn hàng. Tên trường giống hệt JSON của máy chủ. */

export type SaleOrderStatus = "COMPLETED" | "CANCELLED";
/** Chưa trả, trả một phần, đã trả đủ. Máy chủ tự tính từ số tiền khách trả, giao diện không gửi lên. */
export type PaymentStatus = "UNPAID" | "PARTIAL" | "PAID";
export type PaymentMethod = "CASH" | "TRANSFER";

export interface SaleOrderProduct {
  id: string;
  product_id: string | null;
  product_code: string;
  product_name: string;
  product_unit_name: string;
  /** Giá niêm yết lúc bán. */
  product_sale_price: number;
  /** Giá thật sự bán cho khách, khác giá niêm yết khi mặc cả. */
  product_unit_price: number;
  /** Giá nhập lúc bán. Nhân viên thì luôn là null. */
  product_cost_price: number | null;
  product_quantity: number;
  line_total: number;
}

export interface SaleOrder {
  id: string;
  code: string;
  status: SaleOrderStatus;
  payment_status: PaymentStatus;
  payment_method: PaymentMethod;
  customer_name: string | null;
  customer_phone: string | null;
  goods_total: number;
  discount: number;
  total_amount: number;
  paid_amount: number;
  note: string | null;
  account_name: string;
  account_phone: string;
  products: SaleOrderProduct[];
  cancelled_at: string | null;
  cancel_reason: string | null;
  created_at: string;
  updated_at: string;
}

export interface SaleOrderCreateRequest {
  products: { product_id: string; product_quantity: number; product_unit_price: number }[];
  discount: number;
  payment_method: PaymentMethod;
  paid_amount: number;
  customer_name: string;
  customer_phone: string;
  note: string;
  /** Mã của giỏ hàng này. Bấm lưu mấy lần vẫn gửi cùng một mã nên chỉ ra một đơn. */
  client_request_id: string;
  /** true khi người bán đã xem cảnh báo thiếu hàng và bấm "Vẫn bán". */
  allow_negative_stock: boolean;
}

export interface SaleOrderPaymentRequest {
  /** TỔNG số tiền khách đã trả sau lần này, không phải số trả thêm. */
  paid_amount: number;
  /** Số đã trả đang hiện trên màn hình. Khác với số trong máy chủ thì bị từ chối, vì có người vừa thu trước. */
  expected_paid_amount: number;
  /** Bắt buộc khi sửa giảm. */
  reason?: string;
}

/** Một món không đủ hàng, máy chủ gửi kèm lỗi 409. */
export interface SaleOrderShortage {
  product_id: string;
  product_name: string;
  unit_name: string;
  requested: number;
  stock: number;
}

export type SaleOrderField =
  | "id"
  | "code"
  | "status"
  | "customer_name"
  | "customer_phone"
  | "total_amount"
  | "paid_amount"
  | "note"
  | "account_name"
  | "created_at";
