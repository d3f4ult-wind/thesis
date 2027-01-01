export interface Customer {
  id: string;
  code: string;
  name: string;
  phone: string | null;
  created_at: string;
  updated_at: string;
}

export interface CustomerDetail {
  customer: Customer;
  revenue: number;
  debt: number;
  order_count: number;
}

export interface CustomerRequest {
  code: string | null;
  name: string;
  phone: string | null;
}

export type CustomerField = "id" | "code" | "name" | "phone" | "created_at" | "updated_at";
