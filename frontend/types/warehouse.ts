export interface Shop {
  id: string;
  name: string;
  address: string | null;
  role_code: string | null;
  created_at: string;
  updated_at: string;
}

export type ShopField = "name" | "address" | "created_at" | "updated_at";

export interface ShopInfoRequest {
  name: string;
  address: string | null;
}

export interface ShopSaveRequest extends ShopInfoRequest {
  accounts: { account_id: string; role_code: string }[];
}

export interface ShopAccount {
  id: string;
  name: string;
  phone: string;
  role_code: string;
  is_active: boolean;
  created_at: string;
  updated_at: string;
}

export type ShopRole = "MANAGE" | "SALE";

export interface SwitchScope {
  shopId: string;
  role: ShopRole;
}

export type SwitchAccount = Pick<ShopAccount, "id" | "name" | "phone" | "role_code">;

export type ShopAccountDraft = Pick<ShopAccount, "id" | "name" | "phone" | "role_code" | "is_active">;

export interface ProductCategory {
  id: string;
  shop_id: string;
  name: string;
  created_at: string;
  updated_at: string;
}

export interface Product {
  id: string;
  shop_id: string;
  parent_id: string | null;
  product_category_id: string | null;
  unit_id: string | null;
  code: string;
  name: string;
  description: string | null;
  sale_price: number;
  cost_price: number;
  image_url: string | null;
  has_stock: boolean;
  validate_stock: boolean;
  min_stock: number | null;
  max_stock: number | null;
  stock: number;
  attribute_value_ids: string[];
  created_at: string;
  updated_at: string;
}

export interface ProductAttributeValue {
  id: string;
  value: string;
}

export interface ProductAttribute {
  id: string;
  name: string;
  values: ProductAttributeValue[];
}

export interface ProductUnit {
  id: string;
  parent_id: string | null;
  name: string;
  conversion_rate: number | null;
}

export interface ProductDetail {
  product: Product;
  attributes: ProductAttribute[];
  units: ProductUnit[];
  variants: Product[];
}

export interface ProductUpdateRequest {
  product_category_id: string | null;
  unit_id: string | null;
  code: string;
  name: string;
  description: string | null;
  sale_price: number;
  cost_price: number;
  image_url: string | null;
  has_stock: boolean;
  validate_stock: boolean;
  min_stock: number | null;
  max_stock: number | null;
  attribute_value_ids: string[];
}

export interface VariantCreateRequest extends ProductUpdateRequest {
  parent_id: string;
  stock: number;
}

export interface ProductAttributeSelection {
  name: string;
  value: string;
}

export interface ProductCreateRequest {
  product_category_id: string | null;
  code: string;
  name: string;
  description: string | null;
  sale_price: number;
  cost_price: number;
  image_url: string | null;
  has_stock: boolean;
  validate_stock: boolean;
  min_stock: number | null;
  max_stock: number | null;
  stock: number;
  attributes: { name: string; values: string[] }[];
  attribute_values: ProductAttributeSelection[];
  unit: { name: string; sub_units: { name: string; conversion_rate: number }[] } | null;
  unit_name: string | null;
  variants: {
    code: string;
    name: string;
    sale_price: number;
    cost_price: number;
    image_url: string | null;
    has_stock: boolean;
    validate_stock: boolean;
    min_stock: number | null;
    max_stock: number | null;
    stock: number;
    unit_name: string | null;
    attribute_values: ProductAttributeSelection[];
  }[];
}

export type ProductField =
  | "id"
  | "has_stock"
  | "code"
  | "name"
  | "sale_price"
  | "cost_price"
  | "product_category_id"
  | "parent_id"
  | "unit_id"
  | "created_at"
  | "updated_at";

export interface StockItem {
  product_id: string;
  parent_id: string | null;
  product_code: string;
  product_name: string;
  image_url: string | null;
  unit_id: string | null;
  unit_name: string | null;
  has_stock: boolean;
  validate_stock: boolean;
  min_stock: number | null;
  max_stock: number | null;
  stock: number;
}

export interface StockSlip {
  id: string;
  sale_order_id: string | null;
  product_id: string;
  product_code: string;
  product_name: string;
  account_name: string;
  account_phone: string;
  amount: number;
  note: string | null;
  created_at: string;
}

export interface StockCreateRequest {
  product_id: string;
  amount: number;
  note: string | null;
}

export type StockSlipField =
  | "product_id"
  | "product_code"
  | "product_name"
  | "account_name"
  | "account_phone"
  | "amount"
  | "note"
  | "created_at";

export interface ShopAi {
  model: string;
  models: { value: string; name: string }[];
}

export interface ShopAiRequest {
  model: string;
  api_key: string | null;
}
