export type HistoryType = "PRODUCT" | "SHOP" | "STOCK" | "SALE_ORDER";

export interface ActionHistory {
  id: string;
  account_phone: string;
  type: HistoryType;
  action: string;
  detail: string;
  created_at: string;
}

export type HistoryField = "account_phone" | "type" | "action" | "detail" | "created_at";
