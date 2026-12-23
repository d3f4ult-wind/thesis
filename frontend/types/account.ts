export interface Account {
  id: string;
  phone: string;
  is_admin: boolean;
  is_active: boolean;
  created_at: string;
  updated_at: string;
}

export type AccountField = "phone" | "is_admin" | "is_active" | "created_at" | "updated_at";

export interface AccountUpdateRequest {
  phone: string;
  password: string | null;
  is_admin: boolean;
}

export interface AccountCreateRequest {
  phone: string;
  password: string;
  is_admin: boolean;
  is_active: boolean;
}
