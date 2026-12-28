/** Đổi dữ liệu nhật ký thành chữ cho người đọc: tên loại, tên thao tác, tách "thông tin cũ" và "thông tin mới". */
import type { ActionHistory, HistoryType } from "@/types/history";

interface HistoryTypeOption {
  value: HistoryType;
  label: string;
}

/** Nhật ký của một cửa hàng, chủ xem. */
export const SHOP_HISTORY_TYPES: HistoryTypeOption[] = [
  { value: "SALE_ORDER", label: "Đơn hàng" },
  { value: "PRODUCT", label: "Sản phẩm" },
  { value: "STOCK", label: "Kho" },
  { value: "SUPPLIER", label: "Nhà phân phối" },
  { value: "SHOP", label: "Cửa hàng" },
];

/** Nhật ký của quản trị viên: chỉ có chuyện tài khoản, không có tiền và kho. */
export const ADMIN_HISTORY_TYPES: HistoryTypeOption[] = [
  { value: "ACCOUNT", label: "Tài khoản" },
  { value: "SHOP", label: "Cửa hàng" },
];

/** Các thao tác có tên chung chung, phải ghép thêm loại mới rõ: "Đổi giá" -> "Đổi giá sản phẩm". */
const SHORT_ACTIONS = ["Tạo mới", "Sửa đổi", "Xóa", "Ngừng", "Mở lại", "Đổi giá"];

const OLD_HEADING = "Thông tin cũ:\n";
const NEW_HEADING = "\n\nThông tin mới:\n";

export function historyTypeLabel(type: HistoryType): string {
  return [...SHOP_HISTORY_TYPES, ...ADMIN_HISTORY_TYPES].find((item) => item.value === type)?.label ?? type;
}

export function historyAction({ action, type }: Pick<ActionHistory, "action" | "type">): string {
  return SHORT_ACTIONS.includes(action) ? `${action} ${historyTypeLabel(type).toLowerCase()}` : action;
}

export function splitDetail(detail: string): { oldInfo: string | null; info: string } {
  const index = detail.indexOf(NEW_HEADING);
  if (!detail.startsWith(OLD_HEADING) || index < 0) return { oldInfo: null, info: detail };
  return { oldInfo: detail.slice(OLD_HEADING.length, index), info: detail.slice(index + NEW_HEADING.length) };
}

/** Bỏ các dòng để trống ("Mô tả:"), trừ dòng tiêu đề của một danh sách bên dưới ("Sản phẩm:" rồi tới "- Vòi sen: 2 bộ"). */
export function filledLines(info: string): string[] {
  const lines = info.split("\n");
  return lines.filter((line, index) => !/^[^:]+:\s*$/.test(line) || lines[index + 1]?.startsWith("- "));
}

/**
 * Những dòng khác nhau giữa thông tin cũ và mới, để tô đậm. Sửa giá một món có mười dòng thông tin thì chỉ một dòng đổi,
 * không tô thì phải dò bằng mắt.
 */
export function changedLines(oldInfo: string, info: string): Set<string> {
  const oldLines = new Set(oldInfo.split("\n"));
  const newLines = new Set(info.split("\n"));
  return new Set([...[...oldLines].filter((line) => !newLines.has(line)), ...[...newLines].filter((line) => !oldLines.has(line))]);
}
