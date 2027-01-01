export type ExcelImportType = "PRODUCT" | "STOCK_IMPORT" | "STOCK_EXPORT";
export type ExcelColumnType = "TEXT" | "NUMBER" | "BOOLEAN";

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
  image_url: string | null;
}

export interface ExcelImportResponse {
  imported_count: number;
  columns: ExcelColumn[];
  rows: ExcelRow[];
}
