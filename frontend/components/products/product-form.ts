import { MAX_STOCK_AMOUNT, parseQuantity } from "@/lib/stock";
import { formatNumber } from "@/lib/utils";
import { validateName } from "@/lib/validation";
import type { Product, ProductAttribute, ProductUpdateRequest } from "@/types/warehouse";

export interface AttributeRow {
  attributeId: string;
  valueId: string;
}

export interface ProductFormValues {
  name: string;
  code: string;
  description: string;
  categoryId: string;
  unitId: string;
  salePrice: string;
  costPrice: string;
  imageUrl: string | null;
  hasStock: boolean;
  validateStock: boolean;
  stock: string;
  minStock: string;
  maxStock: string;
  attributeRows: AttributeRow[];
}

export type ProductFormErrors = Partial<
  Record<"name" | "code" | "salePrice" | "costPrice" | "stock" | "minStock" | "maxStock" | "attributeRows", string>
>;

export const EMPTY_PRODUCT_FORM: ProductFormValues = {
  name: "",
  code: "",
  description: "",
  categoryId: "",
  unitId: "",
  salePrice: "",
  costPrice: "",
  imageUrl: null,
  hasStock: true,
  validateStock: false,
  stock: "",
  minStock: "",
  maxStock: "",
  attributeRows: [],
};

export function toProductForm(product: Product, attributes: ProductAttribute[]): ProductFormValues {
  return {
    name: product.name,
    code: product.code,
    description: product.description ?? "",
    categoryId: product.product_category_id ?? "",
    unitId: product.unit_id ?? "",
    salePrice: String(product.sale_price),
    costPrice: String(product.cost_price),
    imageUrl: product.image_url,
    hasStock: product.has_stock,
    validateStock: product.validate_stock,
    stock: "",
    minStock: product.min_stock === null ? "" : String(product.min_stock),
    maxStock: product.max_stock === null ? "" : String(product.max_stock),
    attributeRows: attributes.flatMap((attribute) =>
      attribute.values
        .filter((value) => product.attribute_value_ids.includes(value.id))
        .map((value) => ({ attributeId: attribute.id, valueId: value.id })),
    ),
  };
}

function validateStock(values: ProductFormValues): Pick<ProductFormErrors, "stock" | "minStock" | "maxStock"> {
  const stock = parseQuantity(values.stock);
  const minStock = parseQuantity(values.minStock);
  const maxStock = parseQuantity(values.maxStock);
  const errors: Pick<ProductFormErrors, "stock" | "minStock" | "maxStock"> = {};
  if (values.minStock && minStock === null) errors.minStock = "Số lượng không hợp lệ.";
  if (values.maxStock && maxStock === null) errors.maxStock = "Số lượng không hợp lệ.";
  if (minStock !== null && maxStock !== null && minStock > maxStock) {
    errors.maxStock = "Tồn tối đa không được nhỏ hơn tồn tối thiểu.";
  }
  if (!values.hasStock || !values.stock) return errors;
  if (stock === null) errors.stock = "Số lượng không hợp lệ.";
  else if (Math.abs(stock) > MAX_STOCK_AMOUNT) {
    errors.stock = `Số lượng không được vượt quá ${formatNumber(MAX_STOCK_AMOUNT)}.`;
  } else if (values.validateStock && stock > 0 && maxStock !== null && stock > maxStock) {
    errors.stock = "Tồn ban đầu vượt quá mức tối đa.";
  } else if (values.validateStock && stock < 0 && minStock !== null && stock < minStock) {
    errors.stock = "Tồn ban đầu thấp hơn mức tối thiểu.";
  }
  return errors;
}

export function toInitialStock(values: ProductFormValues): number {
  return values.hasStock ? (parseQuantity(values.stock) ?? 0) : 0;
}

export function validateProductForm(values: ProductFormValues): ProductFormErrors {
  return {
    name: validateName(values.name, "Tên sản phẩm"),
    code: values.code.trim().length > 64 ? "Mã sản phẩm không được vượt quá 64 ký tự." : undefined,
    salePrice: values.salePrice ? undefined : "Vui lòng nhập giá bán.",
    costPrice: values.costPrice ? undefined : "Vui lòng nhập giá vốn.",
    ...validateStock(values),
    attributeRows: values.attributeRows.every((row) => row.valueId)
      ? undefined
      : "Chọn đủ thuộc tính và giá trị, hoặc bỏ hàng còn trống.",
  };
}

export function hasErrors(errors: ProductFormErrors): boolean {
  return Object.values(errors).some(Boolean);
}

export function toProductRequest(values: ProductFormValues): ProductUpdateRequest {
  return {
    name: values.name.trim(),
    code: values.code.trim(),
    description: values.description.trim() || null,
    product_category_id: values.categoryId || null,
    unit_id: values.unitId || null,
    sale_price: Number(values.salePrice),
    cost_price: Number(values.costPrice),
    image_url: values.imageUrl,
    has_stock: values.hasStock,
    validate_stock: values.validateStock,
    min_stock: parseQuantity(values.minStock),
    max_stock: parseQuantity(values.maxStock),
    attribute_value_ids: values.attributeRows.map((row) => row.valueId),
  };
}

export function selectedValueNames(attributes: ProductAttribute[], valueIds: string[]): string[] {
  return attributes.flatMap((attribute) =>
    attribute.values.filter((value) => valueIds.includes(value.id)).map((value) => value.value),
  );
}
