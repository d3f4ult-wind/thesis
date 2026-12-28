/** Dữ liệu của form sản phẩm: chuyển qua lại giữa sản phẩm và các ô nhập, và kiểm tra trước khi gửi. */
import { MAX_QUANTITY } from "@/lib/money";
import { parseQuantity, toQuantityText } from "@/lib/stock";
import { validateName } from "@/lib/validation";
import type { Product, ProductAttribute, ProductUpdateRequest } from "@/types/warehouse";

const MAX_CODE_LENGTH = 64;
const MAX_UNIT_LENGTH = 50;
const DEFAULT_UNIT_NAME = "cái";

export interface AttributeRow {
  attributeId: string;
  valueId: string;
}

/** Mọi ô đều giữ dạng chữ để phân biệt "chưa nhập" (rỗng) với số 0. */
export interface ProductFormValues {
  name: string;
  code: string;
  description: string;
  categoryId: string;
  supplierId: string;
  unitName: string;
  salePrice: string;
  costPrice: string;
  imageUrl: string | null;
  hasStock: boolean;
  stock: string;
  minStock: string;
  attributeRows: AttributeRow[];
}

export type ProductFormErrors = Partial<
  Record<"name" | "code" | "unitName" | "salePrice" | "costPrice" | "stock" | "minStock" | "attributeRows", string>
>;

export const EMPTY_PRODUCT_FORM: ProductFormValues = {
  name: "",
  code: "",
  description: "",
  categoryId: "",
  supplierId: "",
  unitName: DEFAULT_UNIT_NAME,
  salePrice: "",
  costPrice: "",
  imageUrl: null,
  hasStock: true,
  stock: "",
  minStock: "",
  attributeRows: [],
};

export function toProductForm(product: Product, attributes: ProductAttribute[]): ProductFormValues {
  return {
    name: product.name,
    code: product.code,
    description: product.description ?? "",
    categoryId: product.product_category_id ?? "",
    supplierId: product.supplier_id ?? "",
    unitName: product.unit_name,
    salePrice: String(product.sale_price),
    costPrice: product.cost_price === null ? "" : String(product.cost_price),
    imageUrl: product.image_url,
    hasStock: product.has_stock,
    stock: "",
    minStock: product.min_stock === 0 ? "" : toQuantityText(product.min_stock),
    attributeRows: attributes.flatMap((attribute) =>
      attribute.values
        .filter((value) => product.attribute_value_ids.includes(value.id))
        .map((value) => ({ attributeId: attribute.id, valueId: value.id })),
    ),
  };
}

/** Số lượng được để trống (tính là 0). Có gõ thì phải là số, không quá 1.000.000. */
function quantityError(value: string): string | undefined {
  if (!value) return undefined;
  const quantity = parseQuantity(value);
  if (quantity === null) return "Số lượng không hợp lệ.";
  return quantity > MAX_QUANTITY ? "Số lượng tối đa 1.000.000." : undefined;
}

export function toInitialStock(values: ProductFormValues): number {
  return values.hasStock ? (parseQuantity(values.stock) ?? 0) : 0;
}

export function validateProductForm(values: ProductFormValues): ProductFormErrors {
  return {
    name: validateName(values.name, "Tên sản phẩm"),
    code:
      values.code.trim().length > MAX_CODE_LENGTH
        ? `Mã sản phẩm không được vượt quá ${MAX_CODE_LENGTH} ký tự.`
        : undefined,
    unitName:
      values.unitName.trim().length > MAX_UNIT_LENGTH
        ? `Đơn vị không được vượt quá ${MAX_UNIT_LENGTH} ký tự.`
        : undefined,
    salePrice: values.salePrice ? undefined : "Vui lòng nhập giá bán.",
    costPrice: values.costPrice ? undefined : "Vui lòng nhập giá nhập. Chưa biết thì gõ 0.",
    stock: values.hasStock ? quantityError(values.stock) : undefined,
    minStock: values.hasStock ? quantityError(values.minStock) : undefined,
    attributeRows: values.attributeRows.every((row) => row.valueId)
      ? undefined
      : "Chọn đủ thuộc tính và giá trị, hoặc bỏ hàng còn trống.",
  };
}

export function hasErrors(errors: ProductFormErrors): boolean {
  return Object.values(errors).some(Boolean);
}

/** Giá bán thấp hơn giá nhập: vẫn cho lưu vì có lúc xả hàng, nhưng phải hỏi lại. */
export function isBelowCost(values: ProductFormValues): boolean {
  return Number(values.salePrice) < Number(values.costPrice);
}

export function toProductRequest(values: ProductFormValues): ProductUpdateRequest {
  return {
    name: values.name.trim(),
    code: values.code.trim(),
    description: values.description.trim() || null,
    product_category_id: values.categoryId || null,
    supplier_id: values.supplierId || null,
    unit_name: values.unitName.trim() || DEFAULT_UNIT_NAME,
    sale_price: Number(values.salePrice),
    cost_price: Number(values.costPrice),
    image_url: values.imageUrl,
    has_stock: values.hasStock,
    min_stock: parseQuantity(values.minStock) ?? 0,
    attribute_value_ids: values.attributeRows.map((row) => row.valueId),
  };
}

/** Dữ liệu sửa sản phẩm, kèm giá đang lưu lúc mở form để máy chủ biết có ai vừa đổi giá không. */
export function toUpdateRequest(values: ProductFormValues, saved: ProductFormValues): ProductUpdateRequest {
  return {
    ...toProductRequest(values),
    expected_sale_price: Number(saved.salePrice),
    expected_cost_price: Number(saved.costPrice),
  };
}

export function selectedValueNames(attributes: ProductAttribute[], valueIds: string[]): string[] {
  return attributes.flatMap((attribute) =>
    attribute.values.filter((value) => valueIds.includes(value.id)).map((value) => value.value),
  );
}
