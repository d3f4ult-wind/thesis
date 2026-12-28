"use client";

/**
 * NHÀ PHÂN PHỐI: danh bạ để gọi khi hết hàng, và để ghi trên phiếu nhập.
 * Nhân viên xem được (cần số điện thoại để gọi hàng), chỉ chủ thêm sửa.
 *
 * Không xóa nhà phân phối, chỉ "ngừng hợp tác": phiếu nhập cũ vẫn cần tên của họ.
 */
import { useState } from "react";
import { CircleAlert, Pencil, Phone, Plus, Search, SearchX, Truck } from "lucide-react";
import { useShop } from "@/components/shops/shop-context";
import { CELL_CLASS } from "@/components/stock/stock-panel";
import { SupplierSheet } from "@/components/suppliers/supplier-sheet";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { CONTROL_CLASS } from "@/components/ui/field";
import { Skeleton } from "@/components/ui/skeleton";
import { StateMessage } from "@/components/ui/state-message";
import { TABLE_CLASS } from "@/components/ui/table";
import { useToast } from "@/components/ui/toast";
import { getSuppliers, updateSupplierActive } from "@/lib/suppliers";
import { useQuery } from "@/lib/use-query";
import { cn, toSearchText } from "@/lib/utils";
import type { Supplier } from "@/types/warehouse";

const HEAD_CLASS =
  "sticky top-0 z-10 whitespace-nowrap border-b border-zinc-200 bg-zinc-50 px-3 py-2.5 font-medium text-zinc-600";

export function SuppliersView() {
  const { shop, isManager } = useShop();
  const showToast = useToast();
  const [keyword, setKeyword] = useState("");
  const [editing, setEditing] = useState<Supplier | "new" | null>(null);
  const [changing, setChanging] = useState<Supplier | null>(null);
  const { data, error, isLoading, reload } = useQuery(`suppliers:${shop.id}`, (signal) =>
    getSuppliers(shop.id, signal),
  );
  const text = toSearchText(keyword);
  const suppliers = data?.filter((item) => toSearchText(`${item.name} ${item.phone ?? ""}`).includes(text)) ?? [];
  const headers = ["Tên", "Điện thoại", "Địa chỉ", "Ghi chú", "Trạng thái", ...(isManager ? ["Thao tác"] : [])];

  const addButton = isManager && (
    <Button onClick={() => setEditing("new")}>
      <Plus className="size-4" strokeWidth={1.75} aria-hidden />
      Thêm nhà phân phối
    </Button>
  );

  return (
    <>
      <section
        aria-label="Nhà phân phối"
        className="flex min-h-0 min-w-0 flex-col overflow-hidden rounded-xl border border-zinc-200 bg-white shadow-xs"
      >
        <div className="flex shrink-0 flex-wrap justify-between gap-2 border-b border-zinc-200 p-3">
          <div className="relative min-w-40 flex-1 lg:max-w-80">
            <Search
              className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-zinc-400"
              strokeWidth={1.75}
              aria-hidden
            />
            <input
              type="search"
              aria-label="Tìm nhà phân phối"
              placeholder="Tìm tên hoặc số điện thoại"
              value={keyword}
              onChange={(event) => setKeyword(event.target.value)}
              className={cn(CONTROL_CLASS, "w-full pl-9")}
            />
          </div>
          {addButton}
        </div>
        {error ? (
          <StateMessage
            icon={CircleAlert}
            title="Không tải được nhà phân phối"
            description={error}
            action={<Button onClick={reload}>Thử lại</Button>}
          />
        ) : data?.length === 0 ? (
          <StateMessage
            icon={Truck}
            title="Chưa có nhà phân phối nào"
            description="Lưu tên và số điện thoại nhà phân phối để chọn khi nhập hàng."
            action={addButton}
          />
        ) : data && suppliers.length === 0 ? (
          <StateMessage
            icon={SearchX}
            title="Không có kết quả phù hợp"
            description="Thử đổi từ khóa tìm kiếm."
            action={<Button onClick={() => setKeyword("")}>Xóa từ khóa</Button>}
          />
        ) : (
          <div className="min-h-0 flex-1 overflow-auto">
            <table aria-busy={isLoading} className={TABLE_CLASS}>
              <thead>
                <tr>
                  {headers.map((label) => (
                    <th key={label} scope="col" className={cn(HEAD_CLASS, label === "Thao tác" && "text-right")}>
                      {label}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody className={cn(data && isLoading && "opacity-50")}>
                {!data
                  ? Array.from({ length: 5 }, (_, index) => (
                      <tr key={index}>
                        {headers.map((label) => (
                          <td key={label} className={CELL_CLASS}>
                            <Skeleton className="h-5 w-24" />
                          </td>
                        ))}
                      </tr>
                    ))
                  : suppliers.map((supplier) => (
                      <tr
                        key={supplier.id}
                        className={cn("hover:bg-yellow-50", !supplier.is_active && "text-zinc-500")}
                      >
                        <td className={cn(CELL_CLASS, "min-w-40 break-words font-medium")}>{supplier.name}</td>
                        <td className={cn(CELL_CLASS, "whitespace-nowrap tabular-nums")}>
                          {supplier.phone ? (
                            <a
                              href={`tel:${supplier.phone.replace(/[^\d+]/g, "")}`}
                              className="inline-flex items-center gap-1.5 rounded hover:text-amber-700 hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
                            >
                              <Phone className="size-3.5 text-zinc-400" strokeWidth={1.75} aria-hidden />
                              {supplier.phone}
                            </a>
                          ) : (
                            "—"
                          )}
                        </td>
                        <td className={cn(CELL_CLASS, "min-w-40 break-words text-zinc-600")}>
                          {supplier.address ?? "—"}
                        </td>
                        <td className={cn(CELL_CLASS, "min-w-40 break-words text-zinc-600")}>{supplier.note ?? "—"}</td>
                        <td className={CELL_CLASS}>
                          {supplier.is_active ? (
                            <Badge tone="success">Đang hợp tác</Badge>
                          ) : (
                            <Badge tone="neutral">Đã ngừng</Badge>
                          )}
                        </td>
                        {isManager && (
                          <td className={cn(CELL_CLASS, "whitespace-nowrap text-right")}>
                            <Button
                              variant="ghost"
                              size="icon"
                              title="Sửa"
                              aria-label={`Sửa ${supplier.name}`}
                              onClick={() => setEditing(supplier)}
                            >
                              <Pencil className="size-4" strokeWidth={1.75} aria-hidden />
                            </Button>
                            <Button
                              variant="ghost"
                              className="h-9 px-2"
                              aria-label={`${supplier.is_active ? "Ngừng hợp tác" : "Hợp tác lại với"} ${supplier.name}`}
                              onClick={() => setChanging(supplier)}
                            >
                              {supplier.is_active ? "Ngừng" : "Hợp tác lại"}
                            </Button>
                          </td>
                        )}
                      </tr>
                    ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
      {editing && (
        <SupplierSheet
          shopId={shop.id}
          supplier={editing === "new" ? null : editing}
          onSaved={(supplier) => {
            setEditing(null);
            showToast(`Đã lưu nhà phân phối ${supplier.name}.`);
            reload();
          }}
          onClose={() => setEditing(null)}
        />
      )}
      {changing && (
        <ConfirmDialog
          title={changing.is_active ? "Ngừng hợp tác" : "Hợp tác lại"}
          description={
            changing.is_active
              ? `${changing.name} sẽ không còn trong danh sách chọn khi lập phiếu nhập. Phiếu nhập cũ vẫn giữ tên.`
              : `${changing.name} sẽ chọn được lại khi lập phiếu nhập.`
          }
          confirmLabel={changing.is_active ? "Ngừng hợp tác" : "Hợp tác lại"}
          isDangerous={changing.is_active}
          onConfirm={async () => {
            await updateSupplierActive(shop.id, changing.id, !changing.is_active);
            setChanging(null);
            showToast(`Đã cập nhật ${changing.name}.`);
            reload();
          }}
          onClose={() => setChanging(null)}
        />
      )}
    </>
  );
}
