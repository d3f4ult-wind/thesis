import { request } from "@/lib/api";
import { compressImage } from "@/lib/image";
import type { DateRange } from "@/lib/statistics";
import type { ExcelImportResponse, ExcelImportType, ExcelRow } from "@/types/excel";
import type { TableFilterRequest } from "@/types/paging";
import type { ProductField } from "@/types/warehouse";

export const MAX_EXCEL_SIZE = 5 * 1024 * 1024;
export const MAX_AI_IMAGES = 5;

function url(path: string, shopId: string, type: ExcelImportType) {
  return `/excel/${path}?shop_id=${encodeURIComponent(shopId)}&type=${type}`;
}

function toBody(rows: ExcelRow[]) {
  return { rows: rows.map(({ row_number, values, image_url }) => ({ row_number, values, image_url })) };
}

async function download(path: string, fileName: string, body?: unknown) {
  const blob = await request<Blob>(path, { method: body ? "POST" : "GET", body, responseType: "blob" });
  const link = document.createElement("a");
  link.href = URL.createObjectURL(blob);
  link.download = fileName;
  link.click();
  window.setTimeout(() => URL.revokeObjectURL(link.href), 1000);
}

export function downloadTemplate(shopId: string, type: ExcelImportType) {
  return download(url("template", shopId, type), `mau-${type.toLowerCase().replace("_", "-")}.xlsx`);
}

export function downloadStatistic(shopId: string, range: DateRange) {
  return download(
    `/statistic/export?shop_id=${encodeURIComponent(shopId)}&from_date=${range.from}&to_date=${range.to}`,
    `thong-ke_${range.from}_${range.to}.xlsx`,
  );
}

export function downloadProducts(shopId: string, body: TableFilterRequest<ProductField>) {
  const today = new Date().toLocaleDateString("sv-SE", { timeZone: "Asia/Ho_Chi_Minh" });
  return download(`/excel/product/export?shop_id=${encodeURIComponent(shopId)}`, `san-pham_${today}.xlsx`, body);
}

export function readExcel(shopId: string, type: ExcelImportType, file: File) {
  const body = new FormData();
  body.append("file", file);
  return request<ExcelImportResponse>(url("read", shopId, type), { method: "POST", body });
}

export async function readProductImages(shopId: string, files: File[]) {
  const body = new FormData();
  for (const file of files) body.append("files", await compressImage(file, true));
  return request<ExcelImportResponse>(`/excel/read-image?shop_id=${encodeURIComponent(shopId)}`, {
    method: "POST",
    body,
  });
}

export function checkExcelRows(shopId: string, type: ExcelImportType, rows: ExcelRow[]) {
  return request<ExcelImportResponse>(url("check", shopId, type), { method: "POST", body: toBody(rows) });
}

export function importExcelRows(shopId: string, type: ExcelImportType, rows: ExcelRow[]) {
  return request<ExcelImportResponse>(url("import", shopId, type), { method: "POST", body: toBody(rows) });
}
