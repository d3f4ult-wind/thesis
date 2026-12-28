"use client";

/**
 * TỜ HOÁ ĐƠN, bố cục theo hoá đơn giấy của quán: tên quán, khách hàng, bảng hàng, tổng cộng, bằng chữ, chữ ký.
 *
 * Cách làm cho vừa một trang: vẽ ra trước, đo chiều cao thật, rồi
 *   - hơi tràn thì giảm cỡ chữ từng nấc 5% (nhiều nhất 25%),
 *   - còn trống thì kẻ thêm dòng trống cho giống hoá đơn giấy,
 *   - đơn quá dài thì để in nhiều trang, tiêu đề bảng tự lặp lại.
 */
import { useLayoutEffect, useRef, useState } from "react";
import { invoiceDate, PAPERS, PX_PER_MM, SAFETY_MM, type InvoiceSettings, type Paper } from "@/lib/invoice";
import { moneyToWords } from "@/lib/money";
import { cn, formatMoney, formatNumber } from "@/lib/utils";
import type { SaleOrder, SaleOrderProduct } from "@/types/sale";
import type { Shop } from "@/types/warehouse";

export interface InvoiceCustomer {
  name: string;
  phone: string;
  address: string;
}

/** Thông tin chưa điền thì in dòng chấm để ghi tay. */
function dots(count: number): string {
  return ".".repeat(count);
}

function quantityText(product: SaleOrderProduct): string {
  return `${formatNumber(product.product_quantity)} ${product.product_unit_name}`;
}

function Head({ shop, order }: { shop: Shop; order: SaleOrder }) {
  return (
    <>
      <div className="invoice-head">
        <div className="invoice-shop">{shop.name}</div>
        {shop.description && <div className="invoice-description">{shop.description}</div>}
        <div className="invoice-contact">ĐC: {shop.address || dots(48)}</div>
        <div className="invoice-contact">ĐT: {shop.phone || dots(32)}</div>
      </div>
      <div className="invoice-title">HÓA ĐƠN BÁN HÀNG</div>
      <div className="invoice-code">Số: {order.code}</div>
    </>
  );
}

function CustomerLines({ customer }: { customer: InvoiceCustomer }) {
  return (
    <>
      <div className="invoice-line">
        <span>Tên khách hàng:</span>
        <span>{customer.name}</span>
      </div>
      <div className="invoice-line">
        <span>Địa chỉ:</span>
        <span>{customer.address}</span>
      </div>
      {customer.phone && (
        <div className="invoice-line">
          <span>Điện thoại:</span>
          <span>{customer.phone}</span>
        </div>
      )}
    </>
  );
}

function Foot({ order }: { order: SaleOrder }) {
  const debt = order.total_amount - order.paid_amount;
  return (
    <>
      <div className="invoice-line invoice-words">
        <span>Bằng chữ:</span>
        <span>{moneyToWords(order.total_amount)}</span>
      </div>
      {order.status !== "CANCELLED" && debt > 0 && (
        <div className="invoice-debt">
          Khách đã trả: <b>{formatMoney(order.paid_amount)}</b>. Còn nợ: <b>{formatMoney(debt)}</b>
        </div>
      )}
      <div className="invoice-date">{invoiceDate(order.created_at)}</div>
      <div className="invoice-sign">
        <div>
          <b>Khách hàng</b>
          <i>(Ký, ghi rõ họ tên)</i>
        </div>
        <div>
          <b>Chủ cửa hàng</b>
          <i>(Ký, ghi rõ họ tên)</i>
        </div>
      </div>
      {order.status === "CANCELLED" && <div className="invoice-void">ĐÃ HỦY</div>}
    </>
  );
}

/** Bảng kẻ ô cho khổ A4, A5. */
function ProductTable({ order, emptyRows }: { order: SaleOrder; emptyRows: number }) {
  return (
    <table className="invoice-table">
      <colgroup>
        {["8%", "42%", "14%", "17%", "19%"].map((width) => (
          <col key={width} style={{ width }} />
        ))}
      </colgroup>
      <thead>
        <tr>
          <th>STT</th>
          <th>Tên hàng</th>
          <th>Số lượng</th>
          <th>Đơn giá</th>
          <th>Thành tiền</th>
        </tr>
      </thead>
      <tbody>
        {order.products.map((product, index) => (
          <tr key={product.id}>
            <td className="invoice-center">{index + 1}</td>
            <td className="invoice-name">{product.product_name}</td>
            <td className="invoice-center">{quantityText(product)}</td>
            <td className="invoice-money">{formatNumber(product.product_unit_price)}</td>
            <td className="invoice-money">{formatNumber(product.line_total)}</td>
          </tr>
        ))}
      </tbody>
      {/* Luôn vẽ ít nhất một dòng trống để đo được chiều cao, không cần thì ẩn đi */}
      <tbody data-empty-rows hidden={emptyRows === 0}>
        {Array.from({ length: Math.max(1, emptyRows) }, (_, index) => (
          <tr key={index}>
            <td className="invoice-center">{order.products.length + index + 1}</td>
            <td />
            <td />
            <td />
            <td />
          </tr>
        ))}
      </tbody>
      {/* Dòng tổng để trong tbody thứ ba, không dùng tfoot: tfoot bị in lặp lại ở cuối mỗi trang */}
      <tbody>
        {order.discount > 0 && (
          <>
            <tr>
              <td colSpan={4} className="invoice-total-label">Cộng tiền hàng</td>
              <td className="invoice-money">{formatNumber(order.goods_total)}</td>
            </tr>
            <tr>
              <td colSpan={4} className="invoice-total-label">Giảm giá</td>
              <td className="invoice-money">{formatNumber(order.discount)}</td>
            </tr>
          </>
        )}
        <tr>
          <td colSpan={4} className="invoice-total-label">Tổng cộng</td>
          <td className="invoice-money">
            <b>{formatNumber(order.total_amount)}</b>
          </td>
        </tr>
      </tbody>
    </table>
  );
}

/** Danh sách gọn cho giấy cuộn: dòng một là tên, dòng hai là số lượng x đơn giá và thành tiền. */
function ProductRoll({ order }: { order: SaleOrder }) {
  return (
    <>
      <div className="invoice-separator" />
      {order.products.map((product, index) => (
        <div key={product.id} className="invoice-item">
          <div className="invoice-item-name">
            {index + 1}. {product.product_name}
          </div>
          <div className="invoice-row">
            <span>
              {quantityText(product)} × {formatNumber(product.product_unit_price)}
            </span>
            <span>{formatNumber(product.line_total)}</span>
          </div>
        </div>
      ))}
      <div className="invoice-separator" />
      {order.discount > 0 && (
        <>
          <div className="invoice-row">
            <span>Cộng tiền hàng</span>
            <span>{formatNumber(order.goods_total)}</span>
          </div>
          <div className="invoice-row">
            <span>Giảm giá</span>
            <span>{formatNumber(order.discount)}</span>
          </div>
        </>
      )}
      <div className="invoice-row invoice-row-total">
        <span>TỔNG CỘNG</span>
        <span>{formatNumber(order.total_amount)}</span>
      </div>
    </>
  );
}

interface Fit {
  emptyRows: number;
  /** Chiều cao trang in, mm. Giấy cuộn thì cao đúng bằng nội dung. */
  pageHeight: number;
  note: string;
}

/**
 * Đo tờ hoá đơn đang vẽ rồi tính cỡ chữ, số dòng trống và chiều cao trang.
 * Cỡ chữ đặt thẳng vào biến CSS của tờ giấy vì phải thử vài cỡ rồi đo lại ngay.
 */
function fitSheet(sheet: HTMLElement, paper: Paper, settings: InvoiceSettings): Fit {
  const content = sheet.firstElementChild as HTMLElement;
  const emptyBody = sheet.querySelector<HTMLTableSectionElement>("[data-empty-rows]");
  const heightAt = (scale: number) => {
    sheet.style.setProperty("--invoice-font", `${((paper.fontSize * scale) / 100).toFixed(2)}pt`);
    return content.getBoundingClientRect().height;
  };

  if (emptyBody) emptyBody.hidden = true;
  let height = heightAt(settings.scale);
  if (paper.height === 0) {
    return { emptyRows: 0, pageHeight: Math.ceil(height / PX_PER_MM + 2 * paper.padding + 2), note: "" };
  }

  const available = (paper.height - 2 * paper.padding - SAFETY_MM) * PX_PER_MM;
  let note = "";
  if (height > available) {
    const minScale = Math.max(70, settings.scale - 25);
    let scale = settings.scale - 5;
    while (scale >= minScale && heightAt(scale) > available) scale -= 5;
    if (scale >= minScale) {
      note = `Đã thu nhỏ chữ còn ${scale}% cho vừa một trang.`;
    } else {
      heightAt(settings.scale);
      note = "Đơn dài hơn một trang, phần sau in tiếp sang trang mới.";
    }
    height = content.getBoundingClientRect().height;
  }

  let emptyRows = 0;
  if (settings.isFilled && emptyBody && height < available) {
    emptyBody.hidden = false;
    const rowHeight = emptyBody.rows[0].getBoundingClientRect().height;
    emptyRows = rowHeight > 0 ? Math.floor((available - height) / rowHeight) : 0;
  }
  if (emptyBody) emptyBody.hidden = emptyRows === 0;
  return { emptyRows, pageHeight: paper.height, note };
}

interface InvoiceSheetProps {
  shop: Shop;
  order: SaleOrder;
  customer: InvoiceCustomer;
  settings: InvoiceSettings;
}

export function InvoiceSheet({ shop, order, customer, settings }: InvoiceSheetProps) {
  const ref = useRef<HTMLDivElement>(null);
  const paper: Paper = PAPERS[settings.paper];
  const [fit, setFit] = useState<Fit>({ emptyRows: 0, pageHeight: paper.height, note: "" });
  const isRoll = paper.height === 0;

  // useLayoutEffect chạy sau khi vẽ nhưng TRƯỚC khi trình duyệt hiện ra, nên không thấy nháy lúc đo
  useLayoutEffect(() => {
    const sheet = ref.current;
    const preview = sheet?.parentElement;
    if (!sheet || !preview) return;
    // Trên điện thoại bản xem trước đang bị thu nhỏ, phải trả về đúng cỡ thật rồi mới đo
    const { zoom } = preview.style;
    preview.style.zoom = "1";
    setFit(fitSheet(sheet, PAPERS[settings.paper], settings));
    preview.style.zoom = zoom;
  }, [shop, order, customer, settings]);

  return (
    <>
      {/* Khổ giấy khi in. margin 0 để trình duyệt không in thêm ngày giờ và địa chỉ web ở mép giấy */}
      <style>{`@page { size: ${paper.width}mm ${fit.pageHeight || 200}mm; margin: 0; }`}</style>
      {fit.note && <p className="invoice-toolbar mb-3 text-center text-sm text-zinc-600">{fit.note}</p>}
      <div
        ref={ref}
        className={cn("invoice-sheet shadow-md", isRoll && "invoice-roll")}
        style={{
          width: `${paper.width}mm`,
          minHeight: isRoll ? undefined : `${paper.height}mm`,
          padding: `${paper.padding}mm`,
        }}
      >
        <div>
          <Head shop={shop} order={order} />
          <CustomerLines customer={customer} />
          {isRoll ? <ProductRoll order={order} /> : <ProductTable order={order} emptyRows={fit.emptyRows} />}
          <Foot order={order} />
        </div>
      </div>
    </>
  );
}
