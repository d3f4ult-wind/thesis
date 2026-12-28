"use client";

/** Xem lại một phiếu nhập. Nhân viên xem phiếu của người khác thì không có giá, vì máy chủ không gửi về. */
import { Overlay, OverlayBody } from "@/components/ui/overlay";
import { TABLE_CLASS } from "@/components/ui/table";
import { moneyToWords } from "@/lib/money";
import { cn, formatDateTime, formatMoney, formatNumber } from "@/lib/utils";
import type { StockReceipt } from "@/types/warehouse";

const CELL_CLASS = "border-b border-zinc-200 px-3 py-2.5";

export function ReceiptDetailSheet({ receipt, onClose }: { receipt: StockReceipt; onClose: () => void }) {
  const hasPrice = receipt.total_amount !== null;
  return (
    <Overlay title={`Phiếu nhập ${receipt.code}`} placement="wide" onClose={onClose}>
      <OverlayBody>
        <dl className="grid grid-cols-[auto_1fr] gap-x-6 gap-y-1.5 text-sm">
          <dt className="text-zinc-600">Thời gian</dt>
          <dd className="tabular-nums">{formatDateTime(receipt.created_at)}</dd>
          <dt className="text-zinc-600">Nhà phân phối</dt>
          <dd className="break-words">{receipt.supplier_name ?? "Không ghi"}</dd>
          <dt className="text-zinc-600">Người nhập</dt>
          <dd>{receipt.account_name}</dd>
          {receipt.note && (
            <>
              <dt className="text-zinc-600">Ghi chú</dt>
              <dd className="break-words">{receipt.note}</dd>
            </>
          )}
        </dl>
        <div className="overflow-x-auto rounded-lg border border-zinc-200">
          <table className={TABLE_CLASS}>
            <thead>
              <tr className="bg-zinc-50 text-zinc-600">
                <th scope="col" className={cn(CELL_CLASS, "font-medium")}>Sản phẩm</th>
                <th scope="col" className={cn(CELL_CLASS, "text-right font-medium")}>Số lượng</th>
                {hasPrice && (
                  <>
                    <th scope="col" className={cn(CELL_CLASS, "text-right font-medium")}>Giá nhập</th>
                    <th scope="col" className={cn(CELL_CLASS, "text-right font-medium")}>Thành tiền</th>
                  </>
                )}
              </tr>
            </thead>
            <tbody className="[&>tr:last-child>td]:border-b-0">
              {receipt.products.map((product) => (
                <tr key={product.id}>
                  <td className={cn(CELL_CLASS, "min-w-40")}>
                    <div className="break-words font-medium">{product.product_name}</div>
                    <div className="font-mono text-xs tabular-nums text-zinc-600">{product.product_code}</div>
                  </td>
                  <td className={cn(CELL_CLASS, "whitespace-nowrap text-right tabular-nums")}>
                    {formatNumber(product.quantity)} {product.product_unit_name}
                  </td>
                  {hasPrice && (
                    <>
                      <td className={cn(CELL_CLASS, "whitespace-nowrap text-right tabular-nums")}>
                        {formatNumber(product.cost_price ?? 0)}
                      </td>
                      <td className={cn(CELL_CLASS, "whitespace-nowrap text-right font-medium tabular-nums")}>
                        {formatNumber(product.line_total ?? 0)}
                      </td>
                    </>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {receipt.total_amount !== null ? (
          <div className="text-right">
            <p className="tabular-nums">
              Tổng tiền hàng <strong className="text-lg font-semibold">{formatMoney(receipt.total_amount)}</strong>
            </p>
            <p className="text-xs text-zinc-600">{moneyToWords(receipt.total_amount)}</p>
          </div>
        ) : (
          <p className="text-sm text-zinc-600">Phiếu do người khác lập nên không hiện giá nhập.</p>
        )}
      </OverlayBody>
    </Overlay>
  );
}
