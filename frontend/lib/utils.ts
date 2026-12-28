/** Các hàm nhỏ dùng ở nhiều nơi: ghép tên lớp CSS, viết số và ngày kiểu Việt Nam. */

/** Ghép tên lớp CSS, bỏ qua giá trị rỗng: cn("a", dungHaySai && "b"). */
export function cn(...classes: (string | false | null | undefined)[]): string {
  return classes.filter(Boolean).join(" ");
}

const DATE_TIME_FORMAT = new Intl.DateTimeFormat("vi-VN", {
  timeZone: "Asia/Ho_Chi_Minh",
  day: "2-digit",
  month: "2-digit",
  year: "numeric",
  hour: "2-digit",
  minute: "2-digit",
});

const NUMBER_FORMAT = new Intl.NumberFormat("vi-VN");

/** 1390000 -> "1.390.000"; 2.5 -> "2,5". */
export function formatNumber(value: number): string {
  return NUMBER_FORMAT.format(value);
}

/** 1390000 -> "1.390.000 đ". Dấu cách không ngắt dòng, để chữ "đ" không rớt xuống dòng dưới. */
export function formatMoney(value: number): string {
  return `${NUMBER_FORMAT.format(value)}\u00a0đ`;
}

/** Luôn hiện theo giờ Việt Nam, dù máy tính đang đặt múi giờ khác. */
export function formatDateTime(value: string): string {
  return DATE_TIME_FORMAT.format(new Date(value));
}

/**
 * Bỏ dấu tiếng Việt và viết thường để tìm không dấu ngay trên màn hình: "Vòi sen Đứng" -> "voi sen dung".
 * Danh sách dài thì máy chủ tìm (database cũng bỏ dấu), hàm này chỉ dùng cho danh sách ngắn đã tải hết.
 */
export function toSearchText(value: string): string {
  // normalize("NFD") tách chữ có dấu thành chữ gốc + dấu rời, rồi xoá các dấu rời. Riêng "đ" không tách được nên đổi tay
  return value.normalize("NFD").replace(/[\u0300-\u036f]/g, "").replace(/đ/g, "d").replace(/Đ/g, "D").toLowerCase().trim();
}
