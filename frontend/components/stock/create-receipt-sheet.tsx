"use client";

/**
 * LẬP PHIẾU NHẬP: nhà phân phối chở hàng tới thì ghi hết các món trên xe vào một phiếu.
 *
 * Lưu xong thì hai thứ đổi cùng lúc: tồn kho cộng thêm, và giá nhập của từng món đổi theo giá lần này.
 * Hàng khuyến mãi (giá lần này thấp hơn thường ngày) thì bỏ chọn ô cập nhật giá nhập.
 *
 * Phiếu đã lưu không sửa không xóa được, nên có dòng "Tồn 12 → 22" ở mỗi món để nhìn lại trước khi lưu.
 */
import { useState } from "react";
import { FileSpreadsheet, Trash2 } from "lucide-react";
import { ImportExcelDialog } from "@/components/excel/import-excel-dialog";
import { AddProductCombobox } from "@/components/sales/add-product-combobox";
import { useShop } from "@/components/shops/shop-context";
import {
  lineErrors,
  loadReceiptLines,
  receiptError,
  receiptLineTotal,
  receiptTotal,
  toReceiptLine,
  type ReceiptLine,
} from "@/components/stock/receipt-draft";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { CONTROL_CLASS, FormError, SelectField, TextField } from "@/components/ui/field";
import { MoneyInput } from "@/components/ui/money-field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { TABLE_CLASS } from "@/components/ui/table";
import { useToast } from "@/components/ui/toast";
import { errorMessage, isConflict, isNetworkError } from "@/lib/api";
import { addQuantity, moneyToWords } from "@/lib/money";
import { createRequestId } from "@/lib/request-id";
import {
  createStockReceipt,
  parseQuantity,
  PRODUCT_ACTIVE,
  sanitizeQuantity,
  STOCK_ENABLED,
  toQuantityText,
} from "@/lib/stock";
import { getSuppliers } from "@/lib/suppliers";
import { useQuery } from "@/lib/use-query";
import { cn, formatMoney, formatNumber } from "@/lib/utils";
import type { Product, StockReceipt } from "@/types/warehouse";

const CELL_CLASS = "border-b border-zinc-200 px-3 py-2.5";

interface CreateReceiptSheetProps {
  /** Món có sẵn trong phiếu khi bấm "Nhập hàng" từ danh sách sắp hết. */
  initialProduct?: Product;
  onSaved: (receipt: StockReceipt) => void;
  onClose: () => void;
}

export function CreateReceiptSheet({ initialProduct, onSaved, onClose }: CreateReceiptSheetProps) {
  const { shop } = useShop();
  const showToast = useToast();
  const [requestId, setRequestId] = useState(createRequestId);
  const [lines, setLines] = useState<ReceiptLine[]>(() => (initialProduct ? [toReceiptLine(initialProduct)] : []));
  const [supplierId, setSupplierId] = useState(initialProduct?.supplier_id ?? "");
  const [note, setNote] = useState("");
  const [isCostUpdated, setIsCostUpdated] = useState(true);
  const [isErrorShown, setIsErrorShown] = useState(false);
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isImporting, setIsImporting] = useState(false);
  const [isLeaving, setIsLeaving] = useState(false);
  const [savedCode, setSavedCode] = useState<string | null>(null);
  const suppliers = useQuery(`suppliers:${shop.id}`, (signal) => getSuppliers(shop.id, signal));
  const activeSuppliers = suppliers.data?.filter((supplier) => supplier.is_active) ?? [];
  const total = receiptTotal(lines);

  function updateLine(productId: string, changes: Partial<ReceiptLine>) {
    setLines((current) => current.map((line) => (line.productId === productId ? { ...line, ...changes } : line)));
    setError("");
  }

  /** Chọn lại món đã có trong phiếu thì cộng thêm 1, không tạo dòng thứ hai (máy chủ không nhận hai dòng cùng một món). */
  function addProduct(product: Product) {
    const existing = lines.find((line) => line.productId === product.id);
    if (existing) {
      updateLine(product.id, { quantity: toQuantityText(addQuantity(parseQuantity(existing.quantity) ?? 0, 1)) });
    } else {
      setLines((current) => [...current, toReceiptLine(product)]);
      setError("");
    }
    // Món đầu tiên có nhà phân phối quen thì chọn luôn cho đỡ phải bấm
    if (!supplierId && activeSuppliers.some((supplier) => supplier.id === product.supplier_id)) {
      setSupplierId(product.supplier_id ?? "");
    }
  }

  async function save(id: string) {
    setError("");
    setIsSubmitting(true);
    try {
      onSaved(
        await createStockReceipt(shop.id, {
          supplier_id: activeSuppliers.some((supplier) => supplier.id === supplierId) ? supplierId : null,
          products: lines.map((line) => ({
            product_id: line.productId,
            quantity: parseQuantity(line.quantity) ?? 0,
            cost_price: Number(line.costPrice),
          })),
          note: note.trim(),
          client_request_id: id,
          update_cost_price: isCostUpdated,
        }),
      );
    } catch (cause) {
      setIsSubmitting(false);
      if (isConflict(cause) && typeof cause.data.saved_receipt_code === "string") {
        setSavedCode(cause.data.saved_receipt_code);
      } else if (isNetworkError(cause)) {
        setError("Mất kết nối khi đang lưu. Kiểm tra mạng rồi bấm Lưu lại, bấm lại không nhập kho hai lần.");
      } else {
        setError(errorMessage(cause));
      }
    }
  }

  function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const nextError = receiptError(lines);
    setIsErrorShown(true);
    setError(nextError);
    if (!nextError) void save(requestId);
  }

  function handleClose() {
    if (lines.length > 0) setIsLeaving(true);
    else onClose();
  }

  return (
    <>
      <Overlay title="Lập phiếu nhập" placement="wide" isBusy={isSubmitting} onClose={handleClose}>
        <form noValidate onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
          <OverlayBody>
            <fieldset disabled={isSubmitting} className="min-w-0 space-y-5">
              <div className="grid gap-4 sm:grid-cols-2">
                <SelectField
                  label="Nhà phân phối"
                  value={supplierId}
                  disabled={!suppliers.data}
                  onChange={(event) => setSupplierId(event.target.value)}
                >
                  <option value="">{suppliers.error ? "Không tải được danh sách" : "Không ghi"}</option>
                  {activeSuppliers.map((supplier) => (
                    <option key={supplier.id} value={supplier.id}>
                      {supplier.name}
                    </option>
                  ))}
                </SelectField>
                <TextField
                  label="Ghi chú"
                  maxLength={255}
                  autoComplete="off"
                  placeholder="Ví dụ: giao thiếu 2 hộp, bù sau"
                  value={note}
                  onChange={(event) => setNote(event.target.value)}
                />
              </div>

              <div className="space-y-2">
                <div className="flex gap-2">
                  <div className="min-w-0 flex-1">
                    <AddProductCombobox
                      shopId={shop.id}
                      filters={[PRODUCT_ACTIVE, STOCK_ENABLED]}
                      onSelect={addProduct}
                    />
                  </div>
                  <Button variant="outline" onClick={() => setIsImporting(true)}>
                    <FileSpreadsheet className="size-4" strokeWidth={1.75} aria-hidden />
                    Lấy từ Excel
                  </Button>
                </div>
                {lines.length === 0 ? (
                  <p className="rounded-lg border border-dashed border-zinc-300 px-4 py-10 text-center text-sm text-zinc-600">
                    Chưa có món nào. Gõ tên hoặc mã ở ô trên để thêm.
                  </p>
                ) : (
                  <div className="overflow-x-auto rounded-lg border border-zinc-200">
                    <table className={TABLE_CLASS}>
                      <thead>
                        <tr className="bg-zinc-50 text-zinc-600">
                          <th scope="col" className={cn(CELL_CLASS, "font-medium")}>Sản phẩm</th>
                          <th scope="col" className={cn(CELL_CLASS, "text-right font-medium")}>Số lượng</th>
                          <th scope="col" className={cn(CELL_CLASS, "text-right font-medium")}>Giá nhập</th>
                          <th scope="col" className={cn(CELL_CLASS, "text-right font-medium")}>Thành tiền</th>
                          <th scope="col" className={CELL_CLASS}>
                            <span className="sr-only">Thao tác</span>
                          </th>
                        </tr>
                      </thead>
                      <tbody className="[&>tr:last-child>td]:border-b-0">
                        {lines.map((line) => {
                          const errors: ReturnType<typeof lineErrors> = isErrorShown ? lineErrors(line) : {};
                          const quantity = parseQuantity(line.quantity);
                          return (
                            <tr key={line.productId} className="align-top">
                              <td className={cn(CELL_CLASS, "min-w-40")}>
                                <div className="break-words font-medium">{line.name}</div>
                                <div className="text-xs tabular-nums text-zinc-600">
                                  Tồn {formatNumber(line.stock)}
                                  {quantity !== null && ` → ${formatNumber(addQuantity(line.stock, quantity))}`}{" "}
                                  {line.unitName}
                                </div>
                              </td>
                              <td className={cn(CELL_CLASS, "text-right")}>
                                <input
                                  autoComplete="off"
                                  inputMode="decimal"
                                  aria-label={`Số lượng nhập ${line.name}`}
                                  aria-invalid={Boolean(errors.quantity)}
                                  value={line.quantity}
                                  onFocus={(event) => event.target.select()}
                                  onChange={(event) =>
                                    updateLine(line.productId, { quantity: sanitizeQuantity(event.target.value) })
                                  }
                                  className={cn(
                                    CONTROL_CLASS,
                                    "h-9 w-20 px-2 text-right tabular-nums",
                                    errors.quantity && "border-rose-400",
                                  )}
                                />
                                {errors.quantity && <p className="mt-1 text-xs text-rose-700">{errors.quantity}</p>}
                              </td>
                              <td className={cn(CELL_CLASS, "text-right")}>
                                <MoneyInput
                                  aria-label={`Giá nhập ${line.name}`}
                                  value={line.costPrice}
                                  isInvalid={Boolean(errors.costPrice)}
                                  onChange={(costPrice) => updateLine(line.productId, { costPrice })}
                                  className="h-9 w-32 px-2!"
                                />
                                <p className={cn("ml-auto max-w-32 text-xs", errors.costPrice ? "text-rose-700" : "text-zinc-500")}>
                                  {errors.costPrice ??
                                    (line.costPrice !== "" ? moneyToWords(Number(line.costPrice)) : "")}
                                </p>
                              </td>
                              <td className={cn(CELL_CLASS, "whitespace-nowrap pt-4 text-right font-medium tabular-nums")}>
                                {formatNumber(receiptLineTotal(line))}
                              </td>
                              <td className={cn(CELL_CLASS, "w-12 px-1.5")}>
                                <Button
                                  variant="ghost"
                                  size="icon"
                                  title="Bỏ khỏi phiếu"
                                  aria-label={`Bỏ ${line.name} khỏi phiếu`}
                                  className="hover:bg-rose-50 hover:text-rose-700"
                                  onClick={() =>
                                    setLines((current) => current.filter((item) => item.productId !== line.productId))
                                  }
                                >
                                  <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
                                </Button>
                              </td>
                            </tr>
                          );
                        })}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>

              {lines.length > 0 && (
                <div className="text-right">
                  <p className="tabular-nums">
                    {lines.length} món, tổng tiền hàng{" "}
                    <strong className="text-lg font-semibold">{formatMoney(total)}</strong>
                  </p>
                  <p className="text-xs text-zinc-600">{moneyToWords(total)}</p>
                </div>
              )}

              <label className="flex items-start gap-2 rounded-lg border border-zinc-200 p-3 text-sm">
                <input
                  type="checkbox"
                  checked={isCostUpdated}
                  onChange={(event) => setIsCostUpdated(event.target.checked)}
                  className="mt-0.5 size-4 shrink-0 accent-yellow-500"
                />
                <span>
                  <span className="font-medium">Đổi giá nhập của sản phẩm theo phiếu này</span>
                  <span className="block text-zinc-600">
                    Bỏ chọn khi là hàng khuyến mãi, hàng tặng, giá lần này không phải giá thường ngày.
                  </span>
                </span>
              </label>
              <FormError message={error} />
            </fieldset>
          </OverlayBody>
          <OverlayFooter>
            <Button variant="outline" disabled={isSubmitting} onClick={handleClose}>
              Đóng
            </Button>
            <Button type="submit" loading={isSubmitting}>
              Lưu phiếu, cộng kho
            </Button>
          </OverlayFooter>
        </form>
      </Overlay>

      {isImporting && (
        <ImportExcelDialog
          shopId={shop.id}
          type="STOCK_RECEIPT"
          title="Lấy hàng nhập từ Excel"
          submitLabel="Đưa vào phiếu"
          onSubmit={async (rows) => {
            const imported = await loadReceiptLines(shop.id, rows);
            // Món có cả trong phiếu lẫn trong file thì lấy theo file
            setLines((current) => [
              ...current.filter((line) => !imported.some((item) => item.productId === line.productId)),
              ...imported,
            ]);
            setIsImporting(false);
            showToast(`Đã đưa ${imported.length} món vào phiếu. Xem lại rồi bấm Lưu phiếu.`);
            return null;
          }}
          onClose={() => setIsImporting(false)}
        />
      )}
      {isLeaving && (
        <ConfirmDialog
          title="Bỏ phiếu đang gõ"
          description="Các món trong phiếu chưa được lưu và sẽ bị bỏ. Kho không thay đổi gì."
          confirmLabel="Bỏ phiếu"
          isDangerous
          onConfirm={async () => onClose()}
          onClose={() => setIsLeaving(false)}
        />
      )}
      {savedCode && (
        <ConfirmDialog
          title="Phiếu này đã lưu trước đó"
          description={`Lần bấm trước máy chủ đã lưu thành phiếu ${savedCode}, nhưng sau đó phiếu trên màn hình bị sửa. Nếu vẫn là lô hàng đó thì đừng lưu thêm, hãy đóng lại và xem phiếu ${savedCode} trong danh sách. Nếu là lô khác thì lưu thành phiếu mới.`}
          confirmLabel="Đây là lô khác, lưu thêm"
          onConfirm={async () => {
            // Đổi mã thì máy chủ mới coi đây là phiếu khác
            const nextId = createRequestId();
            setRequestId(nextId);
            setSavedCode(null);
            await save(nextId);
          }}
          onClose={() => setSavedCode(null)}
        />
      )}
    </>
  );
}
