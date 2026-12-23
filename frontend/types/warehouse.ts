export interface Shop {
  id: string;
  name: string;
  owner_id: string;
  owner_phone: string;
  created_at: string;
  updated_at: string;
}

export type ShopField = "name" | "created_at" | "updated_at";

export type AdminShopField = ShopField | "owner_id" | "owner_phone";

export interface ShopCreateRequest {
  name: string;
  owner_id: string;
}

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
  attribute_value_ids: string[];
}

export interface VariantCreateRequest extends ProductUpdateRequest {
  parent_id: string;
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
  attributes: { name: string; values: string[] }[];
  attribute_values: ProductAttributeSelection[];
  unit: { name: string; sub_units: { name: string; conversion_rate: number }[] } | null;
  variants: {
    code: string;
    name: string;
    sale_price: number;
    cost_price: number;
    image_url: string | null;
    unit_name: string | null;
    attribute_values: ProductAttributeSelection[];
  }[];
}

export type ProductField =
  | "code"
  | "name"
  | "sale_price"
  | "cost_price"
  | "product_category_id"
  | "parent_id"
  | "unit_id"
  | "created_at"
  | "updated_at";
