/**
 * NHỚ GIỎ HÀNG ĐANG GÕ trong trình duyệt, để lỡ F5 hay mất điện thì không phải gõ lại.
 *
 * Mỗi cửa hàng một giỏ. Lưu kèm mã của giỏ (requestId): mất mạng lúc bấm lưu, F5 rồi bấm lưu lại vẫn là mã cũ,
 * nên máy chủ không tạo hai đơn.
 *
 * Mọi chỗ đọc ghi đều nằm trong try/catch, vì có chế độ trình duyệt chặn localStorage. Khi đó chỉ mất phần "nhớ",
 * bán hàng vẫn bình thường.
 */
import { createEmptyOrder, type OrderDraft, type OrderLine } from "@/lib/sales";

const KEY_PREFIX = "thesis-cart:";

function isLine(value: unknown): value is OrderLine {
  const line = value as OrderLine;
  return (
    typeof line?.productId === "string" &&
    typeof line.name === "string" &&
    typeof line.unitName === "string" &&
    Number.isFinite(line.price) &&
    Number.isFinite(line.salePrice) &&
    Number.isFinite(line.quantity)
  );
}

/** Đọc giỏ đã nhớ. Dữ liệu hỏng hoặc của phiên bản cũ thì bắt đầu giỏ mới, không để màn hình bán hàng bị lỗi. */
export function loadCart(shopId: string): OrderDraft {
  const empty = createEmptyOrder();
  try {
    const saved = JSON.parse(localStorage.getItem(KEY_PREFIX + shopId) ?? "null") as Partial<OrderDraft> | null;
    if (!saved || typeof saved.requestId !== "string" || !saved.lines?.every(isLine)) return empty;
    return {
      ...empty,
      requestId: saved.requestId,
      lines: saved.lines,
      discount: Number(saved.discount) || 0,
      discountPercent: typeof saved.discountPercent === "number" ? saved.discountPercent : null,
      customerName: String(saved.customerName ?? ""),
      customerPhone: String(saved.customerPhone ?? ""),
      note: String(saved.note ?? ""),
    };
  } catch {
    return empty;
  }
}

export function saveCart(shopId: string, draft: OrderDraft): void {
  try {
    const isEmpty = draft.lines.length === 0 && !draft.customerName && !draft.customerPhone && !draft.note;
    if (isEmpty) localStorage.removeItem(KEY_PREFIX + shopId);
    else localStorage.setItem(KEY_PREFIX + shopId, JSON.stringify(draft));
  } catch {
    // Trình duyệt chặn lưu: chỉ mất phần nhớ giỏ
  }
}

/** Xoá giỏ của mọi cửa hàng trên máy này, gọi khi đăng xuất. */
export function clearCarts(): void {
  try {
    Object.keys(localStorage)
      .filter((key) => key.startsWith(KEY_PREFIX))
      .forEach((key) => localStorage.removeItem(key));
  } catch {
    // Trình duyệt chặn lưu thì cũng không có gì để xoá
  }
}
