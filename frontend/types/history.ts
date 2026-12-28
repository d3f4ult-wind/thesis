/** Nhật ký thao tác (ai làm gì, lúc nào) và nhật ký lỗi hệ thống. */

export type HistoryType = "PRODUCT" | "SHOP" | "STOCK" | "SALE_ORDER" | "SUPPLIER" | "ACCOUNT";

export interface ActionHistory {
  id: string;
  account_name: string;
  account_phone: string;
  shop_name: string | null;
  type: HistoryType;
  /** Id của đơn hàng, sản phẩm... mà thao tác này động vào. */
  reference_id: string | null;
  action: string;
  detail: string;
  created_at: string;
}

export type HistoryField = "account_name" | "type" | "action" | "detail" | "created_at";

/** Một lỗi bất ngờ của máy chủ. Người dùng chỉ thấy mã lỗi, quản trị viên xem được chi tiết. */
export interface ErrorLog {
  id: string;
  code: string;
  account_name: string | null;
  method: string;
  path: string;
  error_type: string;
  message: string | null;
  stack_trace: string | null;
  resolved_at: string | null;
  created_at: string;
}

export type ErrorLogField = "code" | "path" | "error_type" | "resolved_at" | "created_at";
