"use client";

import { useRef, useState } from "react";
import { hasIncompleteDate, OrderEditor } from "@/components/sales/order-editor";
import { SaleProductPicker } from "@/components/sales/sale-product-picker";
import { Button } from "@/components/ui/button";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { addProduct, createSaleOrder, draftError, EMPTY_ORDER, toRequest } from "@/lib/sales";
import type { SaleOrderCreateRequest } from "@/types/sale";
import type { Shop } from "@/types/warehouse";

export function SaleScreen({ shop }: { shop: Shop }) {
  const showToast = useToast();
  const [draft, setDraft] = useState(EMPTY_ORDER);
  const editorRef = useRef<HTMLFieldSetElement>(null);
  const [version, setVersion] = useState(0);
  const [submitting, setSubmitting] = useState<SaleOrderCreateRequest["status"] | null>(null);

  async function handleSubmit(status: SaleOrderCreateRequest["status"]) {
    const error = hasIncompleteDate(editorRef.current)
      ? "Vui lòng nhập đủ ngày và giờ tạo đơn, hoặc xóa trống."
      : draftError(draft);
    if (error) {
      showToast(error, "error");
      return;
    }
    setSubmitting(status);
    try {
      const order = await createSaleOrder(shop.id, { ...toRequest(draft), status });
      setDraft(EMPTY_ORDER);
      setVersion((value) => value + 1);
      showToast(status === "PAID" ? `Đã thanh toán đơn ${order.code}.` : `Đã lưu đơn ${order.code} chờ xác nhận.`);
    } catch (cause) {
      showToast(errorMessage(cause), "error");
    } finally {
      setSubmitting(null);
    }
  }

  return (
    <>
      <h1 className="mb-4 break-words text-xl font-semibold">Bán hàng – {shop.name}</h1>
      <div className="grid items-start gap-4 lg:grid-cols-[minmax(0,1fr)_minmax(0,1.3fr)]">
        <SaleProductPicker
          shopId={shop.id}
          version={version}
          className="max-h-80 lg:max-h-[calc(100dvh-19rem)]"
          onSelect={(product) => {
            if (!submitting) setDraft((current) => ({ ...current, lines: addProduct(current.lines, product) }));
          }}
        />
        <section
          aria-label="Đơn hàng"
          className="min-w-0 rounded-xl border border-zinc-200 bg-white p-4 shadow-xs"
        >
          <h2 className="mb-3 font-semibold">Đơn hàng mới</h2>
          <fieldset ref={editorRef} disabled={submitting !== null} className="min-w-0">
            <OrderEditor
              shopId={shop.id}
              draft={draft}
              dateHint="Để trống để lấy thời điểm lưu đơn."
              onChange={setDraft}
            />
            <div className="mt-4 flex flex-wrap justify-end gap-2">
              <Button variant="outline" loading={submitting === "PENDING"} onClick={() => handleSubmit("PENDING")}>
                Lưu chờ xác nhận
              </Button>
              <Button loading={submitting === "PAID"} onClick={() => handleSubmit("PAID")}>
                Thanh toán
              </Button>
            </div>
          </fieldset>
        </section>
      </div>
    </>
  );
}
