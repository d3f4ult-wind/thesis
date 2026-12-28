/**
 * TIỀN VÀ SỐ LƯỢNG. Công thức ở đây phải giống hệt máy chủ (backend/shared/util/Money.java), để số trên màn hình
 * lúc báo giá cho khách đúng bằng số được lưu.
 */

/** Giá bán, giá nhập, tiền khách trả: tối đa 10 tỷ. Bằng với giới hạn của máy chủ (Limits.MAX_MONEY). */
export const MAX_MONEY = 10_000_000_000;
export const MAX_MONEY_DIGITS = 11;

/** Tổng một đơn hoặc một phiếu nhập: tối đa 1.000 tỷ. */
export const MAX_DOCUMENT_TOTAL = 1_000_000_000_000;

/** Số lượng: tối đa 1.000.000, không quá 2 số lẻ. */
export const MAX_QUANTITY = 1_000_000;
export const QUANTITY_DECIMALS = 2;
export const QUANTITY_DIGITS = 7;

/**
 * Thành tiền = đơn giá x số lượng, làm tròn tới đồng.
 *
 * Ví dụ: 180.000 x 2,55 = 459.000. 10.050 x 1,13 = 11.356,5 -> 11.357.
 *
 * Vì sao không nhân thẳng price * quantity: máy tính lưu 1,13 không chính xác, 10050 * 1.13 ra 11356.499999999998,
 * làm tròn thành 11.356, lệch máy chủ 1 đồng. Đổi số lượng thành số nguyên (113 phần trăm) rồi mới nhân thì đúng.
 */
export function lineTotal(price: number, quantity: number): number {
  return Math.round((price * Math.round(quantity * 100)) / 100);
}

/** Cộng trừ số lượng mà không ra 0.30000000000000004. */
export function addQuantity(quantity: number, change: number): number {
  return (Math.round(quantity * 100) + Math.round(change * 100)) / 100;
}

const DIGITS = ["không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín"];

/** Đọc một nhóm 3 chữ số. isLeading = nhóm đầu tiên của cả số, khi đó không đọc "không trăm" và "linh". */
function readGroup(value: number, isLeading: boolean): string {
  const hundreds = Math.floor(value / 100);
  const tens = Math.floor(value / 10) % 10;
  const units = value % 10;
  const words: string[] = [];
  if (hundreds > 0 || !isLeading) words.push(`${DIGITS[hundreds]} trăm`);
  if (tens === 0) {
    if (units > 0) words.push(hundreds > 0 || !isLeading ? `linh ${DIGITS[units]}` : DIGITS[units]);
  } else {
    words.push(tens === 1 ? "mười" : `${DIGITS[tens]} mươi`);
    // Tiếng Việt đọc khác ở hàng đơn vị: hai mươi mốt, hai mươi tư, mười lăm
    if (units === 1 && tens > 1) words.push("mốt");
    else if (units === 4 && tens > 1) words.push("tư");
    else if (units === 5) words.push("lăm");
    else if (units > 0) words.push(DIGITS[units]);
  }
  return words.join(" ");
}

function readBelowBillion(value: number, isLeading: boolean): string {
  const groups = [Math.floor(value / 1_000_000), Math.floor(value / 1000) % 1000, value % 1000];
  const names = [" triệu", " nghìn", ""];
  const parts: string[] = [];
  groups.forEach((group, index) => {
    // Nhóm toàn số 0 thì bỏ qua: 1.000.500 đọc là "một triệu năm trăm"
    if (group > 0) parts.push(readGroup(group, isLeading && parts.length === 0) + names[index]);
  });
  return parts.join(" ");
}

function readNumber(value: number): string {
  if (value === 0) return DIGITS[0];
  const billions = Math.floor(value / 1_000_000_000);
  const rest = value % 1_000_000_000;
  const parts: string[] = [];
  if (billions > 0) parts.push(`${readNumber(billions)} tỷ`);
  if (rest > 0) parts.push(readBelowBillion(rest, billions === 0));
  return parts.join(" ");
}

/**
 * Đọc số tiền thành chữ, hiện dưới các ô nhập tiền và dòng "Bằng chữ" trên hoá đơn.
 *
 * Để làm gì: gõ thừa hay thiếu một số 0 thì nhìn dãy số khó thấy, đọc "Năm triệu" thay vì "Năm trăm nghìn" thì thấy ngay.
 *
 * Ví dụ: 80000 -> "Tám mươi nghìn đồng". 1050000 -> "Một triệu không trăm năm mươi nghìn đồng". 0 -> "Không đồng".
 */
export function moneyToWords(value: number): string {
  if (!Number.isSafeInteger(value)) return "";
  const text = readNumber(Math.abs(value));
  return `${text.charAt(0).toUpperCase()}${text.slice(1)} đồng`;
}
