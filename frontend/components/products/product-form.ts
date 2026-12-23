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
  attributeRows: AttributeRow[];
}

export type ProductFormErrors = Partial<Record<"name" | "code" | "salePrice" | "costPrice" | "attributeRows", string>>;

export const EMPTY_PRODUCT_FORM: ProductFormValues = {
  name: "",
  code: "",
  description: "",
  categoryId: "",
  unitId: "",
  salePrice: "",
  costPrice: "",
  imageUrl: null,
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
    attributeRows: attributes.flatMap((attribute) =>
      attribute.values
        .filter((value) => product.attribute_value_ids.includes(value.id))
        .map((value) => ({ attributeId: attribute.id, valueId: value.id })),
    ),
  };
}

export function validateProductForm(values: ProductFormValues): ProductFormErrors {
  return {
    name: validateName(values.name, "Tên sản phẩm"),
    code: values.code.trim().length > 64 ? "Mã sản phẩm không được vượt quá 64 ký tự." : undefined,
    salePrice: values.salePrice ? undefined : "Vui lòng nhập giá bán.",
    costPrice: values.costPrice ? undefined : "Vui lòng nhập giá vốn.",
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
    attribute_value_ids: values.attributeRows.map((row) => row.valueId),
  };
}

export function selectedValueNames(attributes: ProductAttribute[], valueIds: string[]): string[] {
  return attributes.flatMap((attribute) =>
    attribute.values.filter((value) => valueIds.includes(value.id)).map((value) => value.value),
  );
}
