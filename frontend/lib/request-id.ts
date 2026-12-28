/**
 * Sinh mã ngẫu nhiên cho một giỏ hàng, một phiếu nhập hay một lần nhập Excel.
 *
 * Để làm gì: mạng chậm, bấm Lưu hai lần thì máy chủ nhận hai yêu cầu. Cả hai cùng mang một mã nên máy chủ biết là một,
 * chỉ lưu một đơn.
 *
 * crypto.randomUUID chỉ có khi mở trang bằng https hoặc localhost. Mở bằng địa chỉ mạng nội bộ (http://192.168...)
 * thì không có, nên phải có cách thứ hai: tự ghép từ 16 byte ngẫu nhiên.
 */
export function createRequestId(): string {
  if (typeof crypto.randomUUID === "function") return crypto.randomUUID();
  const bytes = crypto.getRandomValues(new Uint8Array(16));
  // Hai dòng này đặt đúng "phiên bản 4" theo quy định của UUID, thiếu thì máy chủ vẫn nhận nhưng không đúng chuẩn
  bytes[6] = (bytes[6] & 0x0f) | 0x40;
  bytes[8] = (bytes[8] & 0x3f) | 0x80;
  const hex = Array.from(bytes, (byte) => byte.toString(16).padStart(2, "0")).join("");
  return [hex.slice(0, 8), hex.slice(8, 12), hex.slice(12, 16), hex.slice(16, 20), hex.slice(20)].join("-");
}
