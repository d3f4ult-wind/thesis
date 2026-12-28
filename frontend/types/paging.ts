/** Khuôn chung của mọi danh sách có tìm kiếm, lọc, sắp xếp và phân trang. Giống hệt TableFilterRequest ở máy chủ. */

export type FilterType =
  | "NULL"
  | "NOT_NULL"
  | "EQUAL"
  | "NOT_EQUAL"
  | "CONTAIN"
  | "NOT_CONTAIN"
  | "START_WITH"
  | "END_WITH"
  | "LT"
  | "LTE"
  | "GT"
  | "GTE"
  | "IN"
  | "NOT_IN";

export interface FilterItem<Field extends string> {
  name: Field;
  type: FilterType;
  value?: string;
  values?: string[];
}

export interface SortItem<Field extends string> {
  name: Field;
  direction: "ASC" | "DESC";
}

export interface TableFilterRequest<Field extends string> {
  keyword?: string;
  from_date?: string;
  to_date?: string;
  filters: FilterItem<Field>[];
  sort?: SortItem<Field>;
  page_index: number;
  page_size: number;
}

export interface PagedResponse<T> {
  items: T[];
  total_items: number;
  page_index: number;
  page_size: number;
}
