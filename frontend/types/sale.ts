export type SaleOrderStatus = "PENDING" | "PAID" | "CANCELLED";

export interface SaleOrderProduct {
  id: string;
  product_id: string | null;
  product_code: string;
  product_name: string;
  product_sale_price: number;
  product_cost_price: number;
  product_quantity: number;
  product_discount: number;
}

export interface SaleOrder {
  id: string;
  code: string;
  status: SaleOrderStatus;
  discount: number;
  note: string | null;
  account_phone: string;
  products: SaleOrderProduct[];
  created_at: string;
  updated_at: string;
}

export interface SaleOrderProductRequest {
  id?: string;
  product_id?: string;
  product_quantity: number;
  product_discount: number;
}

export interface SaleOrderUpdateRequest {
  created_at?: string;
  products: SaleOrderProductRequest[];
  discount: number;
  note: string;
}

export interface SaleOrderCreateRequest extends SaleOrderUpdateRequest {
  status: Exclude<SaleOrderStatus, "CANCELLED">;
}

export type SaleOrderField =
  | "id"
  | "code"
  | "status"
  | "discount"
  | "note"
  | "account_phone"
  | "created_at"
  | "updated_at";
