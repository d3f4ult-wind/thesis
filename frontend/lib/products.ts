import type { PagedResponse, TableFilterRequest } from "@/types/paging";
import type {
  Product,
  ProductAttribute,
  ProductAttributeValue,
  ProductCategory,
  ProductCreateRequest,
  ProductDetail,
  ProductField,
  ProductUnit,
  ProductUpdateRequest,
  VariantCreateRequest,
} from "@/types/warehouse";
import { request } from "@/lib/api";
import { loadAllPages } from "@/lib/paging";

function url(shopId: string, path = "") {
  return `/product${path}?shop_id=${encodeURIComponent(shopId)}`;
}

export function searchProducts(shopId: string, body: TableFilterRequest<ProductField>, signal?: AbortSignal) {
  return request<PagedResponse<Product>>(url(shopId, "/search"), { method: "POST", body, signal });
}

export async function getVariants(shopId: string, parentIds: string[], signal?: AbortSignal): Promise<Product[]> {
  if (parentIds.length === 0) return [];
  return loadAllPages((paging) =>
    searchProducts(
      shopId,
      {
        filters: [{ name: "parent_id", type: "IN", values: parentIds }],
        sort: { name: "created_at", direction: "ASC" },
        ...paging,
      },
      signal,
    ),
  );
}

export function getProduct(shopId: string, id: string, signal?: AbortSignal) {
  return request<ProductDetail>(url(shopId, `/${id}`), { signal });
}

export function createProduct(shopId: string, body: ProductCreateRequest) {
  return request<Product>(url(shopId), { method: "POST", body });
}

export function createVariant(shopId: string, body: VariantCreateRequest) {
  return request<Product>(url(shopId), { method: "POST", body });
}

export function updateProduct(shopId: string, id: string, body: ProductUpdateRequest) {
  return request<Product>(url(shopId, `/${id}`), { method: "PUT", body });
}

export function updateStockStatus(shopId: string, id: string, hasStock: boolean) {
  return request<Product>(url(shopId, `/${id}/stock-status`), { method: "PATCH", body: { has_stock: hasStock } });
}

export function deleteProduct(shopId: string, id: string) {
  return request<boolean>(url(shopId, `/${id}`), { method: "DELETE" });
}

export function deleteProducts(shopId: string, ids: string[]) {
  return request<boolean>(url(shopId, "/delete"), { method: "POST", body: { ids } });
}

export function uploadProductImage(shopId: string, file: File) {
  const body = new FormData();
  body.append("file", file);
  return request<{ image_url: string }>(url(shopId, "/image"), { method: "POST", body });
}

export function getCategories(shopId: string, signal?: AbortSignal) {
  return request<ProductCategory[]>(url(shopId, "/category"), { signal });
}

export function createCategory(shopId: string, name: string) {
  return request<ProductCategory>(url(shopId, "/category"), { method: "POST", body: { name } });
}

export function updateCategory(shopId: string, id: string, name: string) {
  return request<ProductCategory>(url(shopId, `/category/${id}`), { method: "PUT", body: { name } });
}

export function deleteCategory(shopId: string, id: string) {
  return request<boolean>(url(shopId, `/category/${id}`), { method: "DELETE" });
}

export function createAttribute(shopId: string, productId: string, name: string, values: string[]) {
  return request<ProductAttribute>(url(shopId, `/${productId}/attribute`), { method: "POST", body: { name, values } });
}

export function updateAttribute(shopId: string, productId: string, id: string, name: string) {
  return request<boolean>(url(shopId, `/${productId}/attribute/${id}`), { method: "PUT", body: { name } });
}

export function deleteAttribute(shopId: string, productId: string, id: string) {
  return request<boolean>(url(shopId, `/${productId}/attribute/${id}`), { method: "DELETE" });
}

export function createAttributeValue(shopId: string, productId: string, attributeId: string, value: string) {
  return request<ProductAttributeValue>(url(shopId, `/${productId}/attribute/${attributeId}/value`), {
    method: "POST",
    body: { value },
  });
}

export function updateAttributeValue(shopId: string, productId: string, attributeId: string, id: string, value: string) {
  return request<ProductAttributeValue>(url(shopId, `/${productId}/attribute/${attributeId}/value/${id}`), {
    method: "PUT",
    body: { value },
  });
}

export function deleteAttributeValue(shopId: string, productId: string, attributeId: string, id: string) {
  return request<boolean>(url(shopId, `/${productId}/attribute/${attributeId}/value/${id}`), { method: "DELETE" });
}

export function createUnit(
  shopId: string,
  productId: string,
  body: { parent_id: string | null; name: string; conversion_rate: number | null },
) {
  return request<ProductUnit>(url(shopId, `/${productId}/unit`), { method: "POST", body });
}

export function updateUnit(
  shopId: string,
  productId: string,
  id: string,
  body: { name: string; conversion_rate: number | null },
) {
  return request<ProductUnit>(url(shopId, `/${productId}/unit/${id}`), { method: "PUT", body });
}

export function deleteUnit(shopId: string, productId: string, id: string) {
  return request<boolean>(url(shopId, `/${productId}/unit/${id}`), { method: "DELETE" });
}
