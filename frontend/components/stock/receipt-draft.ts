/** Phiếu nhập đang gõ: các dòng hàng, kiểm tra từng dòng, tính tổng, và lấy dòng từ file Excel. */
import { lineTotal, MAX_DOCUMENT_TOTAL, MAX_MONEY, MAX_QUANTITY } from "@/lib/money";
import { searchProducts } from "@/lib/products";
import { parseQuantity, toQuantityText } from "@/lib/stock";
import type { ExcelRow } from "@/types/excel";
import type { Product } from "@/types/warehouse";

/** Một phiếu tối đa 200 món, bằng giới hạn của máy chủ (Limits.MAX_LINES). */
export const MAX_RECEIPT_LINES = 200;

export interface ReceiptLine {
  productId: string;
  code: string;
  name: string;
  unitName: string;
  stock: number;
  /** Số lượng, giữ dạng chữ "2,5" để gõ dở dấu phẩy không bị mất. */
  quantity: string;
  /** Giá nhập một đơn vị, chuỗi chữ số. Rỗng là chưa nhập, khác với hàng tặng giá 0. */
  costPrice: string;
}

export interface ReceiptLineErrors {
  quantity?: string;
  costPrice?: string;
}

/**
 * Chọn một món thì thêm một dòng số lượng 1, giá nhập điền sẵn bằng giá lần trước.
 * Nhân viên không được xem giá nhập lần trước nên ô giá để trống, gõ theo hoá đơn của nhà phân phối.
 */
export function toReceiptLine(product: Product): ReceiptLine {
  return {
    productId: product.id,
    code: product.code,
    name: product.name,
    unitName: product.unit_name,
    stock: product.stock,
    quantity: "1",
    costPrice: product.cost_price ? String(product.cost_price) : "",
  };
}

export function lineErrors(line: ReceiptLine): ReceiptLineErrors {
  const quantity = parseQuantity(line.quantity);
  return {
    quantity:
      quantity === null || quantity <= 0
        ? "Phải lớn hơn 0."
        : quantity > MAX_QUANTITY
          ? "Tối đa 1.000.000."
          : undefined,
    costPrice:
      line.costPrice === ""
        ? "Chưa nhập giá. Hàng tặng thì gõ 0."
        : Number(line.costPrice) > MAX_MONEY
          ? "Tối đa 10 tỷ đồng."
          : undefined,
  };
}

export function receiptLineTotal(line: ReceiptLine): number {
  return lineTotal(Number(line.costPrice), parseQuantity(line.quantity) ?? 0);
}

export function receiptTotal(lines: ReceiptLine[]): number {
  return lines.reduce((total, line) => total + receiptLineTotal(line), 0);
}

/** Câu lỗi đầu tiên của cả phiếu, phiếu hợp lệ thì trả chuỗi rỗng. */
export function receiptError(lines: ReceiptLine[]): string {
  if (lines.length === 0) return "Phiếu chưa có món nào.";
  if (lines.length > MAX_RECEIPT_LINES) return `Một phiếu tối đa ${MAX_RECEIPT_LINES} món, hãy tách thành hai phiếu.`;
  for (const line of lines) {
    const { quantity, costPrice } = lineErrors(line);
    if (quantity) return `${line.name}: số lượng ${quantity.toLowerCase()}`;
    if (costPrice) return `${line.name}: ${costPrice.charAt(0).toLowerCase()}${costPrice.slice(1)}`;
  }
  if (receiptTotal(lines) > MAX_DOCUMENT_TOTAL) return "Tổng tiền quá lớn, vui lòng kiểm tra lại giá và số lượng.";
  return "";
}

const CODES_PER_REQUEST = 100;

/** Đổi các dòng Excel đã kiểm tra thành dòng của phiếu. File chỉ có mã sản phẩm, nên phải hỏi máy chủ tên, đơn vị và tồn. */
export async function loadReceiptLines(shopId: string, rows: ExcelRow[]): Promise<ReceiptLine[]> {
  const products = new Map<string, Product>();
  for (let start = 0; start < rows.length; start += CODES_PER_REQUEST) {
    const codes = rows.slice(start, start + CODES_PER_REQUEST).map((row) => row.values.code);
    const page = await searchProducts(shopId, {
      filters: [{ name: "code", type: "IN", values: codes }],
      page_index: 1,
      page_size: CODES_PER_REQUEST,
    });
    page.items.forEach((product) => products.set(product.code, product));
  }
  return rows.flatMap((row) => {
    const product = products.get(row.values.code);
    if (!product) return [];
    return {
      ...toReceiptLine(product),
      quantity: toQuantityText(Number(row.values.amount.replace(",", "."))),
      costPrice: String(Number(row.values.cost_price)),
    };
  });
}
