import type { HistoryType } from "@/types/history";

export const HISTORY_TYPES: { value: HistoryType; label: string }[] = [
  { value: "PRODUCT", label: "Sản phẩm" },
  { value: "SHOP", label: "Cửa hàng" },
  { value: "STOCK", label: "Kho" },
  { value: "SALE_ORDER", label: "Đơn hàng" },
  { value: "CUSTOMER", label: "Khách hàng" },
  { value: "MONEY", label: "Phiếu tiền" },
];

const OLD_HEADING = "Thông tin cũ:\n";
const NEW_HEADING = "\n\nThông tin mới:\n";

export function historyTypeLabel(type: HistoryType): string {
  return HISTORY_TYPES.find((item) => item.value === type)?.label ?? type;
}

export function splitDetail(detail: string): { oldInfo: string | null; info: string } {
  const index = detail.indexOf(NEW_HEADING);
  if (!detail.startsWith(OLD_HEADING) || index < 0) return { oldInfo: null, info: detail };
  return { oldInfo: detail.slice(OLD_HEADING.length, index), info: detail.slice(index + NEW_HEADING.length) };
}
