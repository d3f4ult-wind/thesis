export interface MoneySlip {
  id: string;
  customer_id: string;
  sale_order_id: string | null;
  sale_order_code: string | null;
  account_name: string;
  account_phone: string;
  amount: number;
  created_at: string;
}

export interface MoneyUpdateRequest {
  amount: number;
  created_at?: string;
}

export type MoneyField =
  | "id"
  | "customer_id"
  | "sale_order_code"
  | "account_name"
  | "account_phone"
  | "amount"
  | "created_at";
