export interface Account {
  id: string;
  phone: string;
  role_code: string;
  is_active: boolean;
  created_at: string;
  updated_at: string;
}

export type AccountField = "phone" | "role_code" | "is_active" | "created_at" | "updated_at";

export interface AccountCreateRequest {
  phone: string;
  password: string;
  role_code: string;
  is_active: boolean;
}
