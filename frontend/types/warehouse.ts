/** Cửa hàng, sản phẩm và kho. Tên trường giống hệt JSON của máy chủ. */

export interface Shop {
  id: string;
  name: string;
  /** Bốn dòng in ở đầu hoá đơn và sổ doanh thu. */
  description: string | null;
  address: string | null;
  phone: string | null;
  tax_code: string | null;
  /** Vai trò của người đang đăng nhập ở cửa hàng này, xem lib/roles.ts. */
  role_code: string | null;
  created_at: string;
  updated_at: string;
}

export type ShopField = "name" | "created_at" | "updated_at";

export interface ShopSaveRequest {
  name: string;
  accounts: { account_id: string; role_code: string }[];
}

/** Chủ sửa thông tin in trên hoá đơn. */
export interface ShopInfoRequest {
  name: string;
  description: string;
  address: string;
  phone: string;
  tax_code: string;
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
  supplier_id: string | null;
  unit_name: string;
  code: string;
  name: string;
  description: string | null;
  sale_price: number;
  /** Nhân viên thì luôn là null, máy chủ không gửi giá nhập về. */
  cost_price: number | null;
  image_url: string | null;
  /** false = không theo dõi tồn, ví dụ công lắp đặt. */
  has_stock: boolean;
  /** Ngưỡng sắp hết: tồn từ mức này trở xuống thì nhắc nhập hàng, không chặn bán. */
  min_stock: number;
  stock: number;
  /** false = đã ngừng kinh doanh, không bán và không nhập được nữa. */
  is_active: boolean;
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

export interface ProductDetail {
  product: Product;
  attributes: ProductAttribute[];
  variants: Product[];
}

/** Các trường chung khi thêm sản phẩm, thêm biến thể và sửa. */
interface ProductBase {
  product_category_id: string | null;
  supplier_id: string | null;
  unit_name: string;
  code: string;
  name: string;
  description: string | null;
  sale_price: number;
  cost_price: number;
  image_url: string | null;
  has_stock: boolean;
  min_stock: number;
}

export interface ProductUpdateRequest extends ProductBase {
  /** Giá đang hiện lúc mở form. Khác với giá trong máy chủ thì bị từ chối, vì có người vừa đổi giá trước. */
  expected_sale_price?: number;
  expected_cost_price?: number;
  attribute_value_ids: string[];
}

export interface VariantCreateRequest extends ProductBase {
  parent_id: string;
  stock: number;
  attribute_value_ids: string[];
}

export interface ProductAttributeSelection {
  name: string;
  value: string;
}

export interface ProductCreateRequest extends ProductBase {
  stock: number;
  attributes: { name: string; values: string[] }[];
  attribute_values: ProductAttributeSelection[];
  variants: (Omit<ProductBase, "product_category_id" | "supplier_id" | "description"> & {
    stock: number;
    attribute_values: ProductAttributeSelection[];
  })[];
}

export type ProductField =
  | "id"
  | "has_stock"
  | "is_active"
  | "code"
  | "name"
  | "sale_price"
  | "cost_price"
  | "product_category_id"
  | "supplier_id"
  | "parent_id"
  | "created_at"
  | "updated_at";

/** Nhà phân phối. */
export interface Supplier {
  id: string;
  name: string;
  phone: string | null;
  address: string | null;
  note: string | null;
  /** false = đã ngừng hợp tác, không chọn được cho phiếu nhập mới. */
  is_active: boolean;
  created_at: string;
}

export interface SupplierRequest {
  name: string;
  phone: string;
  address: string;
  note: string;
}

export interface StockItem {
  product_id: string;
  parent_id: string | null;
  product_code: string;
  product_name: string;
  image_url: string | null;
  unit_name: string;
  has_stock: boolean;
  is_active: boolean;
  min_stock: number;
  stock: number;
}

/** Loại của một dòng sổ kho: vì sao tồn thay đổi. */
export type StockType = "OPENING" | "SALE" | "SALE_CANCEL" | "RECEIPT" | "ADJUST";

/** Một dòng sổ kho. Sổ chỉ thêm, không có API sửa hay xoá. */
export interface StockHistory {
  id: string;
  type: StockType;
  sale_order_id: string | null;
  stock_receipt_id: string | null;
  product_id: string;
  product_code: string;
  product_name: string;
  unit_name: string;
  account_name: string;
  amount: number;
  /** Tồn còn lại sau dòng này. */
  balance: number;
  note: string | null;
  created_at: string;
}

export type StockHistoryField =
  | "product_id"
  | "type"
  | "product_code"
  | "product_name"
  | "account_name"
  | "amount"
  | "note"
  | "created_at";

export interface StockAdjustRequest {
  product_id: string;
  /** Số đếm được trên kệ. */
  actual_stock: number;
  /** Tồn đang hiện trên màn hình lúc đếm. */
  expected_stock: number;
  note: string;
}

export interface StockReceiptProduct {
  id: string;
  product_id: string;
  product_code: string;
  product_name: string;
  product_unit_name: string;
  quantity: number;
  /** null khi nhân viên xem phiếu của người khác. */
  cost_price: number | null;
  line_total: number | null;
}

/** Phiếu nhập hàng: một lần nhà phân phối giao hàng, có nhiều món. */
export interface StockReceipt {
  id: string;
  code: string;
  supplier_id: string | null;
  supplier_name: string | null;
  total_amount: number | null;
  note: string | null;
  account_name: string;
  products: StockReceiptProduct[];
  created_at: string;
}

export type StockReceiptField = "code" | "supplier_id" | "note" | "account_name" | "created_at";

export interface StockReceiptCreateRequest {
  supplier_id: string | null;
  products: { product_id: string; quantity: number; cost_price: number }[];
  note: string;
  client_request_id: string;
  update_cost_price: boolean;
}
