/**
 * KHỔ GIẤY IN HOÁ ĐƠN. Quán chưa chọn máy in nên hỗ trợ nhiều khổ, chọn một lần rồi trình duyệt nhớ.
 *
 * Khổ "tờ" (A4, A5): bảng kẻ ô như hoá đơn giấy đang dùng, tự kẻ thêm dòng trống cho đủ trang.
 * Khổ "cuộn" (80 mm, 58 mm): cho máy in nhiệt, in gọn, dài bao nhiêu cắt bấy nhiêu.
 */

export interface Paper {
  label: string;
  /** Rộng và cao, đơn vị mm. height = 0 là giấy cuộn, cao theo nội dung. */
  width: number;
  height: number;
  padding: number;
  /** Cỡ chữ gốc, đơn vị pt, trước khi nhân với tỷ lệ người dùng chọn. */
  fontSize: number;
}

export const PAPERS = {
  A4: { label: "A4 dọc (210 × 297 mm)", width: 210, height: 297, padding: 12, fontSize: 12 },
  A5: { label: "A5 dọc (148 × 210 mm)", width: 148, height: 210, padding: 8, fontSize: 10 },
  A5_LANDSCAPE: { label: "A5 ngang (210 × 148 mm)", width: 210, height: 148, padding: 8, fontSize: 10 },
  ROLL_80: { label: "Giấy cuộn 80 mm", width: 80, height: 0, padding: 4, fontSize: 9.5 },
  ROLL_58: { label: "Giấy cuộn 58 mm", width: 58, height: 0, padding: 2.5, fontSize: 8 },
} as const satisfies Record<string, Paper>;

export type PaperName = keyof typeof PAPERS;

export const FONT_SCALES = [80, 90, 100, 110, 120, 130];

export interface InvoiceSettings {
  paper: PaperName;
  scale: number;
  /** Kẻ thêm dòng trống cho đủ một trang, giống tờ hoá đơn giấy. */
  isFilled: boolean;
}

const DEFAULT_SETTINGS: InvoiceSettings = { paper: "A4", scale: 100, isFilled: true };
const SETTINGS_KEY = "thesis-invoice";

/** Trình duyệt coi 1 inch = 96 px = 25,4 mm khi in, nên đổi qua lại chính xác được. */
export const PX_PER_MM = 96 / 25.4;

/** Chừa thêm 3 mm phòng sai số làm tròn của máy in, không thì vài px tràn ra thành một trang trắng. */
export const SAFETY_MM = 3;

export function loadInvoiceSettings(): InvoiceSettings {
  try {
    const saved = JSON.parse(localStorage.getItem(SETTINGS_KEY) ?? "{}") as Partial<InvoiceSettings>;
    return {
      paper: saved.paper && saved.paper in PAPERS ? saved.paper : DEFAULT_SETTINGS.paper,
      scale: FONT_SCALES.includes(Number(saved.scale)) ? Number(saved.scale) : DEFAULT_SETTINGS.scale,
      isFilled: saved.isFilled !== false,
    };
  } catch {
    return DEFAULT_SETTINGS;
  }
}

export function saveInvoiceSettings(settings: InvoiceSettings): void {
  try {
    localStorage.setItem(SETTINGS_KEY, JSON.stringify(settings));
  } catch {
    // Trình duyệt chặn lưu thì chỉ mất phần nhớ khổ giấy, vẫn in được
  }
}

const DATE_FORMAT = new Intl.DateTimeFormat("vi-VN", {
  timeZone: "Asia/Ho_Chi_Minh",
  day: "2-digit",
  month: "2-digit",
  year: "numeric",
});

/** "Ngày 27 tháng 12 năm 2026". */
export function invoiceDate(value: string): string {
  const parts = Object.fromEntries(DATE_FORMAT.formatToParts(new Date(value)).map(({ type, value: text }) => [type, text]));
  return `Ngày ${parts.day} tháng ${parts.month} năm ${parts.year}`;
}
