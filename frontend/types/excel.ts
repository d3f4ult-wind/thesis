/** Nhập từ Excel: danh sách sản phẩm (PRODUCT) và hàng nhà phân phối vừa chở tới (STOCK_RECEIPT). */

export type ExcelImportType = "PRODUCT" | "STOCK_RECEIPT";
export type ExcelColumnType = "TEXT" | "NUMBER" | "BOOLEAN" | "DECIMAL";

export interface ExcelColumn {
  name: string;
  label: string;
  type: ExcelColumnType;
  required: boolean;
}

export interface ExcelRow {
  row_number: number;
  values: Record<string, string>;
  errors: Record<string, string>;
  notes: Record<string, string>;
}

export interface ExcelImportResponse {
  imported_count: number;
  columns: ExcelColumn[];
  rows: ExcelRow[];
}
