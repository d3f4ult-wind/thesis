/** Tải file mẫu, đọc file Excel, đọc ảnh bằng AI, và tải các file báo cáo về máy. */
import { request } from "@/lib/api";
import { compressImage } from "@/lib/image";
import type { DateRange } from "@/lib/statistics";
import type { ExcelImportResponse, ExcelImportType, ExcelRow } from "@/types/excel";

export const MAX_EXCEL_SIZE = 5 * 1024 * 1024;
export const MAX_AI_IMAGES = 5;

function url(path: string, shopId: string, type: ExcelImportType) {
  return `/excel/${path}?shop_id=${encodeURIComponent(shopId)}&type=${type}`;
}

function toBody(rows: ExcelRow[]) {
  return { rows: rows.map(({ row_number, values }) => ({ row_number, values })) };
}

/** Tải file cần gửi kèm vé vào cửa nên không dùng link thường được: lấy nội dung về trước rồi mới bấm hộ một link tạm. */
async function download(path: string, fileName: string) {
  const blob = await request<Blob>(path, { responseType: "blob" });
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

/** Sổ doanh thu mẫu S1a-HKD để kê khai thuế. */
export function downloadRevenueBook(shopId: string, range: DateRange) {
  return download(
    `/statistic/revenue-book?shop_id=${encodeURIComponent(shopId)}&from_date=${range.from}&to_date=${range.to}`,
    `so-doanh-thu-S1a_${range.from}_${range.to}.xlsx`,
  );
}

export function readExcel(shopId: string, type: ExcelImportType, file: File) {
  const body = new FormData();
  body.append("file", file);
  return request<ExcelImportResponse>(url("read", shopId, type), { method: "POST", body });
}

export async function readProductImages(shopId: string, files: File[]) {
  const body = new FormData();
  for (const file of files) body.append("files", await compressImage(file));
  return request<ExcelImportResponse>(`/excel/read-image?shop_id=${encodeURIComponent(shopId)}`, {
    method: "POST",
    body,
  });
}

export function checkExcelRows(shopId: string, type: ExcelImportType, rows: ExcelRow[]) {
  return request<ExcelImportResponse>(url("check", shopId, type), { method: "POST", body: toBody(rows) });
}

/** Lưu danh sách sản phẩm. requestId giống nhau thì máy chủ chỉ nhận một lần, bấm Nhập hai lần không ra sản phẩm trùng. */
export function importProductRows(shopId: string, rows: ExcelRow[], requestId: string) {
  return request<ExcelImportResponse>(`/excel/import?shop_id=${encodeURIComponent(shopId)}`, {
    method: "POST",
    body: { ...toBody(rows), client_request_id: requestId },
  });
}
